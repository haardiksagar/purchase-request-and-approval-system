export type UserRole = 'EMPLOYEE' | 'MANAGER' | 'PROCUREMENT';

export interface AuthUser {
  id: number;
  fullName: string;
  role: UserRole;
}

export type RequestStatus =
  | 'DRAFT'
  | 'PENDING_MANAGER'
  | 'PENDING_PROCUREMENT'
  | 'APPROVED'
  | 'REJECTED'
  | 'ORDERED';

export type Stage = 'MANAGER' | 'PROCUREMENT';
export type ApprovalDecision = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface RequestItem {
  productId: number;
  productName: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface Approval {
  stage: Stage;
  decision: ApprovalDecision;
  approverName: string | null;
  comment: string | null;
  decidedAt: string | null;
}

export interface PurchaseRequest {
  id: number;
  requesterName: string;
  justification: string;
  status: RequestStatus;
  totalAmount: number;
  poNumber: string | null;
  createdAt: string;
  items: RequestItem[];
  approvals: Approval[];
}

export interface Product {
  id: number;
  sku: string;
  name: string;
  category: string;
  unitPriceInr: number;
}

export interface ParsedRequestResponse {
  items: { productId: number; quantity: number }[];
  neededByDate: string | null;
  justification: string;
}
