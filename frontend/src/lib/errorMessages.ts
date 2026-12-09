import { ApiError } from './api';

const CODE_MESSAGES: Record<string, string> = {
  DUPLICATE_DECISION:      'This request was already decided.',
  CONCURRENT_MODIFICATION: 'This request was just updated by someone else. Refreshing now.',
  INVALID_TRANSITION:      'This action is no longer valid for the request’s current status.',
  SELF_APPROVAL_FORBIDDEN: 'You cannot approve or reject your own request.',
  NOT_STEP_APPROVER:       'You are not the assigned approver for this step.',
  NOT_REQUESTER:           'Only the original requester can submit this draft.',
  NOT_PROCUREMENT:         'Only procurement staff can perform this action.',
  FORBIDDEN:               'You do not have permission to perform this action.',
  VALIDATION_FAILED:       'Please fix the highlighted fields below.',
};

export function friendlyErrorMessage(err: unknown, fallback = 'Something went wrong'): string {
  if (err instanceof ApiError) {
    return CODE_MESSAGES[err.code] ?? err.message ?? fallback;
  }
  return err instanceof Error ? err.message : fallback;
}
