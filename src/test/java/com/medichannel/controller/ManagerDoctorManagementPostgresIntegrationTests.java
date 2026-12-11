package com.medichannel.controller;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.medichannel.config.WorkHoursClockTestConfiguration;
import com.medichannel.entity.Doctor;
import com.medichannel.entity.Role;
import com.medichannel.entity.Specialisation;
import com.medichannel.entity.User;
import com.medichannel.repository.DoctorRepository;
import com.medichannel.repository.RoleRepository;
import com.medichannel.repository.SpecialisationRepository;
import com.medichannel.repository.UserRepository;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:postgresql://127.0.0.1:55432/medichannel_test",
    "spring.datasource.username=postgres",
    "spring.datasource.password=local_test_only_password",
    "spring.datasource.driver-class-name=org.postgresql.Driver",
    "spring.flyway.enabled=true",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.jpa.show-sql=false",
    "spring.jpa.open-in-view=false",
    "spring.jpa.properties.hibernate.jdbc.time_zone=UTC"
})
@Import(WorkHoursClockTestConfiguration.class)
@AutoConfigureMockMvc
@Transactional
class ManagerDoctorManagementPostgresIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private SpecialisationRepository specialisationRepository;
    @Autowired private DoctorRepository doctorRepository;

    private static RequestPostProcessor tokenFor(UUID userId, String role) {
        return jwt()
                .jwt(j -> j.subject(userId.toString()).claim("role", role))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private User createUser(String roleName, String email) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User u = new User(role, email, "hashed-password");
        u.activateAfterVerification();
        return userRepository.saveAndFlush(u);
    }

    @Test
    void managerRosterIncludesUnavailableDoctorsAndSupportsEditPersistence() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String registrationNumber = String.format(
                "SLMC-%05d",
                java.util.concurrent.ThreadLocalRandom.current().nextInt(90000, 100000)
        );
        User manager = createUser("MANAGER", "mgr-" + suffix + "@test.local");
        User customer = createUser("CUSTOMER", "cust-" + suffix + "@test.local");
        User docUser = createUser("DOCTOR", "doc-" + suffix + "@test.local");

        Specialisation spec = specialisationRepository.saveAndFlush(
                new Specialisation("MgmtSpec " + suffix, "Management edit test"));
        Doctor unavailableDoc = doctorRepository.saveAndFlush(new Doctor(
                docUser,
                spec,
                "KasunTest",
                "PereraTest",
                registrationNumber,
                "MBBS, MD",
                "Initial bio",
                new BigDecimal("3500.00")
        ));
        unavailableDoc.updateAvailability(false);
        doctorRepository.saveAndFlush(unavailableDoc);

        // Public /doctors still excludes unavailable doctor
        mockMvc.perform(get("/api/v1/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].doctorId", not(hasItem(unavailableDoc.getId().toString()))));

        // Unauthenticated, CUSTOMER, and DOCTOR cannot access /doctors/manage
        mockMvc.perform(get("/api/v1/doctors/manage"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/doctors/manage").with(tokenFor(customer.getId(), "CUSTOMER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/doctors/manage").with(tokenFor(docUser.getId(), "DOCTOR")))
                .andExpect(status().isForbidden());

        // MANAGER receives unavailable doctor with full profile
        mockMvc.perform(get("/api/v1/doctors/manage").with(tokenFor(manager.getId(), "MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.doctorId == '" + unavailableDoc.getId() + "')].registrationNumber")
                        .value(hasItem(registrationNumber)))
                .andExpect(jsonPath("$[?(@.doctorId == '" + unavailableDoc.getId() + "')].available")
                        .value(hasItem(false)));

        // MANAGER updates unavailable doctor's profile and change persists
        String updateBody = """
                {
                  "firstName": "KasunTest",
                  "lastName": "PereraUpdated",
                  "registrationNumber": "%s",
                  "qualification": "MBBS, MD (Cardiology)",
                  "biography": "Updated bio for QA verification",
                  "specialisationId": "%s",
                  "consultationFee": 4200.00
                }
                """.formatted(registrationNumber, spec.getId());

        mockMvc.perform(put("/api/v1/doctors/" + unavailableDoc.getId())
                        .with(tokenFor(manager.getId(), "MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("PereraUpdated"))
                .andExpect(jsonPath("$.biography").value("Updated bio for QA verification"))
                .andExpect(jsonPath("$.consultationFee").value(4200.0));

        mockMvc.perform(get("/api/v1/doctors/manage").with(tokenFor(manager.getId(), "MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.doctorId == '" + unavailableDoc.getId() + "')].lastName")
                        .value(hasItem("PereraUpdated")))
                .andExpect(jsonPath("$[?(@.doctorId == '" + unavailableDoc.getId() + "')].biography")
                        .value(hasItem("Updated bio for QA verification")));

        // An update that omits biography (for example the admin account edit
        // form) must preserve the stored biography instead of clearing it.
        String updateWithoutBiography = """
                {
                  "firstName": "KasunTest",
                  "lastName": "PereraAdminEdit",
                  "registrationNumber": "%s",
                  "qualification": "MBBS",
                  "specialisationId": "%s",
                  "consultationFee": 4300.00
                }
                """.formatted(registrationNumber, spec.getId());

        mockMvc.perform(put("/api/v1/doctors/" + unavailableDoc.getId())
                        .with(tokenFor(manager.getId(), "MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateWithoutBiography))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("PereraAdminEdit"))
                .andExpect(jsonPath("$.biography").value("Updated bio for QA verification"));

        mockMvc.perform(get("/api/v1/doctors/manage").with(tokenFor(manager.getId(), "MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.doctorId == '" + unavailableDoc.getId() + "')].biography")
                        .value(hasItem("Updated bio for QA verification")));
    }
}
