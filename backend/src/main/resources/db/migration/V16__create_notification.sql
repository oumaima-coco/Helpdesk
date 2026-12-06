CREATE TABLE notification (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recipient_id BIGINT       NOT NULL REFERENCES app_user (id),
    ticket_id    BIGINT       NOT NULL REFERENCES ticket (id),
    type         VARCHAR(30)  NOT NULL,
    actor_name   VARCHAR(150),
    read_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_notification_recipient ON notification (recipient_id, id DESC);