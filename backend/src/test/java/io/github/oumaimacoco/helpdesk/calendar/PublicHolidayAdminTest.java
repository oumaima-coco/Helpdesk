package io.github.oumaimacoco.helpdesk.calendar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.oumaimacoco.helpdesk.security.KeycloakRealmRoleConverter;
import io.github.oumaimacoco.helpdesk.user.AppUser;
import io.github.oumaimacoco.helpdesk.user.AppUserRepository;
import io.github.oumaimacoco.helpdesk.user.Role;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PublicHolidayAdminTest {

    private static final String URL = "/api/admin/holidays";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PublicHolidayRepository holidays;

    @Autowired
    private AppUserRepository users;

    private AppUser admin;
    private AppUser agent;

    @BeforeEach
    void createPeople() {
        admin = person("admin");
        agent = person("agent");
    }

    @Test
    void adminAddsListsAndDeletesALunarHoliday() throws Exception {
        String response = mockMvc.perform(post(URL)
                        .with(as(admin, Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\": \"2099-03-10\", \"name\": \"  Eid al-Fitr  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.date").value("2099-03-10"))
                .andExpect(jsonPath("$.name").value("Eid al-Fitr"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(response, "$.id")).longValue();

        mockMvc.perform(get(URL).with(as(admin, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].name".formatted(id), hasItem("Eid al-Fitr")));

        mockMvc.perform(delete(URL + "/" + id).with(as(admin, Role.ADMIN)))
                .andExpect(status().isNoContent());

        assertThat(holidays.existsByHolidayDate(LocalDate.of(2099, 3, 10))).isFalse();
    }

    @Test
    void theSameDateCannotBeAddedTwice() throws Exception {
        addHoliday("2099-05-27", "Eid al-Adha").andExpect(status().isCreated());

        addHoliday("2099-05-27", "Eid al-Adha").andExpect(status().isConflict());
    }

    @Test
    void aFixedHolidayDateIsRejected() throws Exception {
        addHoliday("2099-03-20", "Independence Day").andExpect(status().isConflict());
    }

    @Test
    void aHolidayNeedsAName() throws Exception {
        addHoliday("2099-06-16", "   ").andExpect(status().isBadRequest());
    }

    @Test
    void onlyAdministratorsCanManageHolidays() throws Exception {
        mockMvc.perform(get(URL).with(as(agent, Role.AGENT)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(URL)
                        .with(as(agent, Role.AGENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\": \"2099-08-25\", \"name\": \"Mawlid\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deletingAnUnknownHolidayReturnsNotFound() throws Exception {
        mockMvc.perform(delete(URL + "/999999999").with(as(admin, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    private org.springframework.test.web.servlet.ResultActions addHoliday(String date, String name) throws Exception {
        return mockMvc.perform(post(URL)
                .with(as(admin, Role.ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"date\": \"" + date + "\", \"name\": \"" + name + "\"}"));
    }

    private AppUser person(String name) {
        return users.save(new AppUser(UUID.randomUUID(), name + "-" + UUID.randomUUID() + "@test.local",
                "Test " + name, "en"));
    }

    private static SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor as(AppUser user, Role... roles) {
        return jwt()
                .jwt(token -> token
                        .subject(user.getKeycloakId().toString())
                        .claim("email", user.getEmail())
                        .claim("name", user.getFullName())
                        .claim("realm_access", Map.of("roles", Arrays.stream(roles).map(Role::name).toList())))
                .authorities(new KeycloakRealmRoleConverter());
    }
}