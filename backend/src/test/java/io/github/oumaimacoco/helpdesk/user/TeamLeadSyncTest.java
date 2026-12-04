package io.github.oumaimacoco.helpdesk.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.oumaimacoco.helpdesk.security.KeycloakRealmRoleConverter;
import io.github.oumaimacoco.helpdesk.team.Team;
import io.github.oumaimacoco.helpdesk.team.TeamRepository;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeamLeadSyncTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TeamRepository teams;

    @Autowired
    private AppUserRepository users;

    @Test
    void teamLeadFlagFollowsTheRolesInTheToken() throws Exception {
        Team team = teams.save(new Team("Test team " + UUID.randomUUID()));
        AppUser colleague = new AppUser(UUID.randomUUID(), "colleague-" + UUID.randomUUID() + "@test.local",
                "Test colleague", "en");
        colleague.joinTeam(team);
        users.save(colleague);

        mockMvc.perform(get("/api/tickets").with(as(colleague, Role.AGENT, Role.TEAM_LEAD)))
                .andExpect(status().isOk());
        assertThat(users.findById(colleague.getId()).orElseThrow().isTeamLead()).isTrue();

        mockMvc.perform(get("/api/tickets").with(as(colleague, Role.AGENT)))
                .andExpect(status().isOk());
        assertThat(users.findById(colleague.getId()).orElseThrow().isTeamLead()).isFalse();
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