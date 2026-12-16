export type Role = "STUDENT" | "FACULTY" | "ADMIN";
export interface UserSession {
  id: number;
  username: string;
  full_name: string;
  role: Role;
  token: string;
}
export interface Resource {
  maintenance_from?: string;
  maintenance_until?: string;
  maintenanceFrom?: string | null;
  maintenanceUntil?: string | null;
  active?: boolean;
  maintenance?: boolean;
  capacity?: number | null;
  opens?: string | null;
  closes?: string | null;
  location?: string;
  id: number;
  title: string;
  description: string | null;
  owner_name: string;
  category: string;
  created_at?: string;
}
export interface Booking {
  rejection_reason?: string;
  id: number;
  requester_name: string;
  resource_id: number;
  purpose: string;
  participant_count: number;
  start_at: string;
  end_at: string;
  priority: string;
  status: string;
  created_at?: string;
}
export interface ResourceRequest {
  id: number;
  resource_id: number;
  requester_name: string;
  status: string;
  requested_at: string;
  updated_at?: string;
}
export interface Notification {
  id: number;
  user_id: number;
  message: string;
  type: string;
  is_read: boolean;
  created_at: string;
}
export interface Utilization {
  resource_id: number;
  resource_title: string;
  category: string;
  confirmed_booking_count: number;
}
export interface AuditEntry {
  id: number;
  user_id: number | null;
  action: string;
  entity_type: string;
  entity_id: number | null;
  details: string | null;
  created_at: string;
}
export interface ApiEnvelope<T> {
  success: boolean;
  status: number;
  message: string;
  data: T;
}
