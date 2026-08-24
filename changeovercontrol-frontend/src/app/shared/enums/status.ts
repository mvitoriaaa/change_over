export enum Status {
  IN_PROGRESS = 'IN_PROGRESS',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED',
  REJECTED = 'REJECTED',
  DEFAULT = 'DEFAULT',
  NO_STARTED = 'NO_STARTED',
  FINISHED = 'FINISHED',
  LATE = 'LATE',
  PARTIAL_DELIVERY = 'PARTIAL_DELIVERY',
  INCOMING = 'INCOMING'
}

export function getStatusFromKey(keyString: string): Status {
  const enumKeys = Object.keys(Status);
  if (enumKeys.includes(keyString)) {
    return Status[keyString as keyof typeof Status];
  }
  return Status.DEFAULT;
}

export function getKeyFromStatus(statusValue: Status): string {
  const entry = Object.entries(Status).find(([key, val]) => val === statusValue);
  return entry ? entry[0] : 'DEFAULT';
}
