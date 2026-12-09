export type UserRole = 'EMPLOYEE' | 'MANAGER' | 'PROCUREMENT';

export interface AuthUser {
  id: number;
  fullName: string;
  role: UserRole;
}
