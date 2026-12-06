import { TicketEventType } from '../tickets/ticket.model';

export interface AppNotification {
  id: number;
  ticketId: number;
  ticketReference: string;
  ticketTitle: string;
  type: TicketEventType;
  actorName: string | null;
  read: boolean;
  createdAt: string;
}

export interface UnreadCount {
  count: number;
}
