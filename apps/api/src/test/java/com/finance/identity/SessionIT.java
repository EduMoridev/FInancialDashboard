package com.finance.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.finance.shared.Sha256;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;

class SessionIT extends HttpIT {

    private static final String SESSIONS = "/api/v1/auth/sessions";

    @Autowired
    private FindByIndexNameSessionRepository<? extends Session> sessions;

    @AfterEach
    void restoreDefaultSettings() {
        jdbc.sql("DELETE FROM user_settings").update();
    }

    @Test
    void listShowsOnlyTheOwnersSessionsWithoutTheirRealIds() throws Exception {
        String laptop = ownerSession();
        ownerSession();
        createSessionOfAnotherUser(sessions);

        String body = send(request(SESSIONS).header("Cookie", laptop)).body();

        assertThat(body.split("\"id\":")).hasSize(3);
        assertThat(body).containsOnlyOnce("\"current\":true").contains("\"userAgent\":\"Java-http-client");
        for (String realId : jdbc.sql("SELECT session_id FROM spring_session").query(String.class).list()) {
            assertThat(body).doesNotContain(realId);
        }
    }

    @Test
    void revokingEndsThatSessionOnly() throws Exception {
        String lost = ownerSession();
        String lostId = currentId(lost);
        String laptop = ownerSession();

        assertThat(revoke(lostId, laptop).statusCode()).isEqualTo(204);

        assertThat(me(lost).statusCode()).isEqualTo(401);
        assertThat(me(laptop).statusCode()).isEqualTo(200);
        assertProblem(revoke(lostId, laptop), 404, "NOT_FOUND");
    }

    @Test
    void anotherUsersSessionLooksInexistent() throws Exception {
        String othersId = createSessionOfAnotherUser(sessions);

        assertProblem(revoke(Sha256.hex(othersId), ownerSession()), 404, "NOT_FOUND");
        assertThat(sessions.findById(othersId)).isNotNull();
    }

    @Test
    void revokingRequiresARecentLogin() throws Exception {
        String session = ownerSession();
        String id = currentId(session);
        age("11 minutes");

        assertProblem(revoke(id, session), 403, "REAUTHENTICATION_REQUIRED");
        assertThat(me(session).statusCode()).isEqualTo(200);
    }

    @Test
    void sessionEndsTwentyFourHoursAfterLoginEvenInUse() throws Exception {
        String session = ownerSession();

        age("23 hours 59 minutes");
        assertThat(me(session).statusCode()).isEqualTo(200);

        age("1 minute");
        assertProblem(me(session), 401, "UNAUTHENTICATED");
        assertThat(jdbc.sql("SELECT count(*) FROM spring_session").query(Integer.class).single()).isZero();
    }

    @Test
    void idleTimeAppliesToOpenSessionsAndToTheNextLogins() throws Exception {
        String laptop = ownerSession();
        ownerSession();
        assertThat(send(request("/api/v1/settings").header("Cookie", laptop)).body()).isEqualTo("{\"idleMinutes\":30}");

        HttpResponse<String> changed = changeIdleMinutes("5", laptop);
        ownerSession();

        assertThat(changed.body()).isEqualTo("{\"idleMinutes\":5}");
        assertThat(jdbc.sql("SELECT max_inactive_interval FROM spring_session").query(Integer.class).list())
                .containsExactly(300, 300, 300);
    }

    @Test
    void idleTimeOutsideTheLimitsIsRejected() throws Exception {
        String session = ownerSession();

        for (String invalid : new String[] {"4", "241", "null"}) {
            assertProblem(changeIdleMinutes(invalid, session), 400, "BAD_REQUEST");
        }
    }

    private HttpResponse<String> changeIdleMinutes(String minutes, String session) throws Exception {
        return send(withCsrf(request("/api/v1/settings").header("Content-Type", "application/json")
                .method("PATCH", BodyPublishers.ofString("{\"idleMinutes\":" + minutes + "}")), session));
    }

    private HttpResponse<String> revoke(String id, String session) throws Exception {
        return send(withCsrf(request(SESSIONS + "/" + id).DELETE(), session));
    }

    private String currentId(String session) throws Exception {
        String body = send(request(SESSIONS).header("Cookie", session)).body();
        return body.replaceAll(".*\"id\":\"([0-9a-f]{64})\"[^}]*\"current\":true.*", "$1");
    }

    private void age(String interval) {
        jdbc.sql("UPDATE spring_session SET creation_time = creation_time - extract(epoch FROM ?::interval) * 1000")
                .param(interval).update();
    }

    private static <S extends Session> String createSessionOfAnotherUser(FindByIndexNameSessionRepository<S> sessions) {
        S session = sessions.createSession();
        session.setAttribute(FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME, UUID.randomUUID().toString());
        sessions.save(session);
        return session.getId();
    }
}
