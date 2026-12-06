DELETE FROM ticket_comment WHERE internal;
ALTER TABLE ticket_comment DROP COLUMN internal;