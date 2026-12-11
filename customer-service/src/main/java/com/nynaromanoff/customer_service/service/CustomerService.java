package com.nynaromanoff.customer_service.service;

import com.nynaromanoff.customer_service.dto.AddressResponse;
import com.nynaromanoff.customer_service.dto.CustomerRequest;
import com.nynaromanoff.customer_service.dto.CustomerResponse;
import com.nynaromanoff.customer_service.model.Customer;
import com.nynaromanoff.customer_service.repository.CustomerRepository;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final Keycloak keycloakAdmin;
    private final String realm;

    public CustomerService(CustomerRepository customerRepository,
                           Keycloak keycloakAdmin,
                           @Value("${keycloak.realm}") String realm) {
        this.customerRepository = customerRepository;
        this.keycloakAdmin = keycloakAdmin;
        this.realm = realm;
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        log.info(
                "👤 [CustomerService] Iniciando cadastro para: {}",
                request.email()
        );

        String email = request.email().toLowerCase().trim();
        String cpf = request.cpf().replaceAll("[^0-9]", "");

        // Valida TUDO o que dá para validar antes de criar o usuário no Keycloak.
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw conflito("Este endereço de e-mail já está cadastrado.");
        }
        if (customerRepository.existsByCpf(cpf)) {
            throw conflito("Este CPF já está cadastrado.");
        }

        Customer customer = Customer.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(email)
                .cpf(cpf)
                .active(true)
                .addresses(
                        request.address() != null
                                ? new ArrayList<>(request.address())
                                : new ArrayList<>()
                )
                .build();

        String keycloakUserId = provisionarNoKeycloak(request, email);

        // O Keycloak não participa da transação do banco: se ela não for confirmada
        // (erro ao gravar, CPF/e-mail duplicado em cadastros simultâneos...), desfaz o usuário criado lá.
        removerDoKeycloakSeNaoConfirmar(keycloakUserId);

        customer.setKeycloakUserId(keycloakUserId);

        try {
            customer = customerRepository.saveAndFlush(customer);
        } catch (DataIntegrityViolationException e) {
            if (violouUnicidade(e)) {
                // Outro cadastro com o mesmo e-mail/CPF gravou entre a validação e o save.
                throw conflito("Este e-mail ou CPF já está cadastrado.");
            }
            // Campo obrigatório vazio, texto maior que a coluna (ex.: UF com 3 letras)...
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dados do cadastro inválidos.", e);
        }

        log.info(
                "💾 [Postgres] Cliente persistido. ID={}, KeycloakID={}",
                customer.getId(),
                customer.getKeycloakUserId()
        );

        return toResponse(customer);
    }

    /** SQLState 23505 = unique_violation no PostgreSQL. */
    private static boolean violouUnicidade(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    private static ResponseStatusException conflito(String mensagem) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensagem);
    }

    private void removerDoKeycloakSeNaoConfirmar(String keycloakUserId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    removerDoKeycloak(keycloakUserId);
                }
            }
        });
    }

    private void removerDoKeycloak(String keycloakUserId) {
        try (Response response = keycloakAdmin.realm(realm).users().delete(keycloakUserId)) {
            if (response.getStatus() == 204 || response.getStatus() == 404) {
                log.info("↩️ [Keycloak] Cadastro desfeito: usuário {} removido.", keycloakUserId);
            } else {
                log.error("❌ [Keycloak] Não foi possível remover o usuário {} (status {}). Remova manualmente.",
                        keycloakUserId, response.getStatus());
            }
        } catch (Exception e) {
            log.error("❌ [Keycloak] Falha ao remover o usuário {}. Remova manualmente.", keycloakUserId, e);
        }
    }

    private CustomerResponse toResponse(Customer customer) {

        List<AddressResponse> addresses =
                customer.getAddresses()
                        .stream()
                        .map(addr -> new AddressResponse(
                                addr.getZipCode(),
                                addr.getStreet(),
                                addr.getNumber(),
                                addr.getComplement(),
                                addr.getNeighborhood(),
                                addr.getCity(),
                                addr.getState()
                        ))
                        .toList();

        return new CustomerResponse(
                customer.getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getActive(),
                addresses
        );
    }

    private String provisionarNoKeycloak(CustomerRequest request, String email) {
        log.info("🛡️ [Keycloak] Comunicando com a API Admin para registrar credencial...");

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setTemporary(false);
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(request.password());

        UserRepresentation user = new UserRepresentation();
        user.setEnabled(true);
        user.setUsername(email);
        user.setEmail(email);
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setCredentials(Collections.singletonList(credential));
        user.setEmailVerified(true);


        try (Response response = keycloakAdmin.realm(realm).users().create(user)) {
            if (response.getStatus() == 201) {
                String location = response.getHeaderString("Location");

                if (location == null || location.isBlank()) {
                    throw new RuntimeException("Keycloak criou o usuário, mas não retornou o Location.");
                }
                String keycloakUserId = location.substring(location.lastIndexOf("/") + 1);
                log.info("✅ [Keycloak] Usuário criado com ID: {}", keycloakUserId);
                return keycloakUserId;

            } else if (response.getStatus() == 409) {
                log.warn("⚠️ [Keycloak] Conflito: Usuário já existe no provedor de identidades.");
                throw conflito("Este e-mail já está registrado no servidor de autenticação.");
            } else {
                log.error("❌ [Keycloak] Erro desconhecido ao provisionar. Status: {}", response.getStatus());
                throw new RuntimeException("Falha ao integrar credenciais com o servidor de identidade.");
            }
        }
    }

    @Transactional(readOnly = true)
    public CustomerResponse findById(java.util.UUID id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente não localizado."));
        
        List<AddressResponse> listaDeDtos = customer.getAddresses().stream()
                .map(addr -> new AddressResponse(
                        addr.getZipCode(),
                        addr.getStreet(),
                        addr.getNumber(),
                        addr.getComplement(),
                        addr.getNeighborhood(),
                        addr.getCity(),
                        addr.getState()
                ))
                .toList();
        return new CustomerResponse(customer.getId(), customer.getFirstName(), customer.getLastName(), customer.getEmail(), customer.getActive(), listaDeDtos);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCurrentCustomer(String keycloakUserId) {

        Customer customer = customerRepository
                .findByKeycloakUserId(keycloakUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado."
                ));

        return toResponse(customer);
    }
}
