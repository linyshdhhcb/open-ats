export function positiveId(value: string): number | undefined {
  if (!/^[1-9]\d*$/.test(value.trim())) return;
  const id = Number(value);
  return Number.isSafeInteger(id) ? id : undefined;
}

export function departmentIds(value: string): number[] {
  const ids = value.trim().split(/[\s,，、]+/).map(positiveId);
  if (ids.some((id) => id === undefined)) return [];
  return [...new Set(ids.filter((id) => id !== undefined))];
}

// One in-memory identifier per confirmed operation, including a retry after a lost response.
export function requestId() {
  return Array.from(crypto.getRandomValues(new Uint8Array(16)), (byte) => byte.toString(16).padStart(2, '0')).join('');
}
