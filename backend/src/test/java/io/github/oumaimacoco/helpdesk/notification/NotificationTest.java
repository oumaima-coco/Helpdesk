package io.github.oumaimacoco.helpdesk.notification;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.oumaimacoco.helpdesk.category.Category;
import io.github.oumaimacoco.helpdesk.category.CategoryRepository;
import io.github.oumaimacoco.helpdesk.security.KeycloakRealmRoleConverter;
import io.github.oumaimacoco.helpdesk.team.Team;
import io.github.oumaimacoco.helpdesk.team.TeamRepository;
import io.github.oumaimacoco.helpdesk.ticket.Ticket;
import io.github.oumaimacoco.helpdesk.ticket.TicketChanged;
import io.github.oumaimacoco.helpdesk.ticket.TicketEventType;
import io.github.oumaimacoco.helpdesk.user.AppUser;
import io.github.oumaimacoco.helpdesk.user.AppUserRepository;
import io.github.oumaimacoco.helpdesk.user.Role;
import jakarta.persistence.EntityManager;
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
class NotificationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TeamRepository teams;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private NotificationListener listener;

    @Autowired
    private EntityManager entityManager;

    private AppUser requester;
    private AppUser agent;
    private AppUser lead;
    private AppUser outsider;
    private Category category;

    @BeforeEach
    void createPeopleAndTeams() {
        Team team = teams.save(new Team("Test team " + UUID.randomUUID()));
        Team otherTeam = teams.save(new Team("Other team " + UUID.randomUUID()));
        category = categories.save(new Category("Test FR", "Test AR", "Test EN", team));

        requester = person("requester", null, false);
        agent = person("agent", team, false);
        lead = person("lead", team, true);
        outsider = person("outsider", otherTeam, false);
    }

    @Test
    void newTicketNotifiesTheTeamButNotTheRequester() throws Exception {
        createTicket();

        mockMvc.perform(get("/api/notifications").with(as(agent, Role.AGENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("CREATED"))
                .andExpect(jsonPath("$[0].ticketTitle").value("Printer jam"))
                .andExpect(jsonPath("$[0].actorName").value(requester.getFullName()))
                .andExpect(jsonPath("$[0].read").value(false));

        assertUnread(lead, 1, Role.AGENT, Role.TEAM_LEAD);
        assertUnread(requester, 0, Role.REQUESTER);
        assertUnread(outsider, 0, Role.AGENT);
    }

    @Test
    void requestingInformationNotifiesTheRequester() throws Exception {
        long id = createTicket();
        action(id, "take");
        action(id, "start");
        requestInfo(id);

        mockMvc.perform(get("/api/notifications").with(as(requester, Role.REQUESTER)))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].type").value("INFO_REQUESTED"))
                .andExpect(jsonPath("$[0].actorName").value(agent.getFullName()))
                .andExpect(jsonPath("$[0].ticketId").value(id));
    }

    @Test
    void answerNotifiesTheAssignedAgent() throws Exception {
        long id = createTicket();
        action(id, "take");
        action(id, "start");
        requestInfo(id);

        mockMvc.perform(post("/api/tickets/" + id + "/comments")
                        .with(as(requester, Role.REQUESTER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\": \"The one on floor 2\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/notifications").with(as(agent, Role.AGENT)))
                .andExpect(jsonPath("$[0].type").value("INFO_PROVIDED"))
                .andExpect(jsonPath("$[0].actorName").value(requester.getFullName()));
    }

    @Test
    void nobodyIsNotifiedOfTheirOwnAction() throws Exception {
        long id = createTicket();
        action(id, "take");

        mockMvc.perform(get("/api/notifications").with(as(agent, Role.AGENT)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("CREATED"));
    }

    @Test
    void markingNotificationsAsReadLowersTheCount() throws Exception {
        long id = createTicket();
        action(id, "take");
        action(id, "start");
        assertUnread(requester, 2, Role.REQUESTER);

        String list = mockMvc.perform(get("/api/notifications").with(as(requester, Role.REQUESTER)))
                .andReturn().getResponse().getContentAsString();
        long first = ((Number) JsonPath.read(list, "$[0].id")).longValue();

        mockMvc.perform(post("/api/notifications/" + first + "/read").with(as(requester, Role.REQUESTER)))
                .andExpect(status().isNoContent());
        assertUnread(requester, 1, Role.REQUESTER);

        mockMvc.perform(post("/api/notifications/read-all").with(as(requester, Role.REQUESTER)))
                .andExpect(status().isNoContent());
        assertUnread(requester, 0, Role.REQUESTER);
    }

    @Test
    void nobodyCanMarkSomeoneElsesNotification() throws Exception {
        createTicket();
        String list = mockMvc.perform(get("/api/notifications").with(as(agent, Role.AGENT)))
                .andReturn().getResponse().getContentAsString();
        long agentNotification = ((Number) JsonPath.read(list, "$[0].id")).longValue();

        mockMvc.perform(post("/api/notifications/" + agentNotification + "/read").with(as(requester, Role.REQUESTER)))
                .andExpect(status().isNotFound());
        assertUnread(agent, 1, Role.AGENT);
    }

    @Test
    void ticketNotPickedUpInTimeNotifiesOnlyTheTeamLead() throws Exception {
        long id = createTicket();
        Ticket ticket = entityManager.find(Ticket.class, id);

        listener.on(new TicketChanged(ticket, TicketEventType.PICKUP_OVERDUE, null, null));

        mockMvc.perform(get("/api/notifications").with(as(lead, Role.AGENT, Role.TEAM_LEAD)))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("PICKUP_OVERDUE"))
                .andExpect(jsonPath("$[0].actorName").doesNotExist());
        assertUnread(agent, 1, Role.AGENT);
    }

    private long createTicket() throws Exception {
        String response = mockMvc.perform(post("/api/tickets")
                        .with(as(requester, Role.REQUESTER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Printer jam\", \"description\": \"It jams\", \"categoryId\": "
                                + category.getId() + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private void action(long id, String action) throws Exception {
        mockMvc.perform(post("/api/tickets/" + id + "/" + action).with(as(agent, Role.AGENT)))
                .andExpect(status().isOk());
    }

    private void requestInfo(long id) throws Exception {
        mockMvc.perform(post("/api/tickets/" + id + "/request-info")
                        .with(as(agent, Role.AGENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Which printer is it?\"}"))
                .andExpect(status().isOk());
    }

    private void assertUnread(AppUser user, int expected, Role... roles) throws Exception {
        mockMvc.perform(get("/api/notifications/unread-count").with(as(user, roles)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(expected));
    }

    private AppUser person(String name, Team team, boolean teamLead) {
        AppUser user = new AppUser(UUID.randomUUID(), name + "-" + UUID.randomUUID() + "@test.local", "Test " + name, "en");
        if (team != null) {
            user.joinTeam(team);
        }
        user.syncTeamLead(teamLead);
        return users.save(user);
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