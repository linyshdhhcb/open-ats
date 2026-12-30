import type { Definition, Field, FormAnswers, FormValue, Language, Translation } from '/@/types/application/form-types';

export const textFor = (label: Translation, locale: string) => label[locale as Language] || label.zh_CN;

export function answerText(field: Field, answer: FormValue, locale: string) {
  const label = (id: string) => {
    const item = field.options?.find(o => o.key === id);
    return item ? textFor(item.label, locale) : id;
  };
  if (Array.isArray(answer)) return answer.map(label).join(', ');
  return typeof answer === 'string' && field.options ? label(answer) : answer;
}

export function visibleFields(definition: Definition, answers: FormAnswers) {
  const fields = new Map(definition.fields.map(field => [field.key, field]));
  return definition.fields.filter(field => {
    const seen = new Set<string>();
    while (field.when) {
      const { key, is } = field.when;
      const parent = fields.get(key);
      const value = answers[key];
      if (!parent || seen.has(key) || !parent.options?.some(option => !option.disabled && option.key === is) ||
          !(value === is || Array.isArray(value) && value.includes(is))) return false;
      seen.add(key);
      field = parent;
    }
    return true;
  });
}

export function currentAnswers(definition: Definition, answers: FormAnswers): FormAnswers {
  const clean: FormAnswers = {};
  for (const field of visibleFields(definition, answers)) {
    const value = answers[field.key];
    if (value == null || typeof value === 'string' && !value.trim()) continue;
    if (field.options) {
      const enabled = new Set(field.options.filter(option => !option.disabled).map(option => option.key));
      if (Array.isArray(value)) {
        const items = value.filter(item => enabled.has(item));
        if (items.length) clean[field.key] = items;
      } else if (typeof value === 'string' && enabled.has(value)) clean[field.key] = value;
    } else clean[field.key] = value;
  }
  return clean;
}

export function formChanges(current: Definition, original?: Definition) {
  const fields = new Map(original?.fields.map(field => [field.key, field]));
  const changes = current.fields.flatMap(field => {
    const previous = fields.get(field.key);
    fields.delete(field.key);
    return JSON.stringify(previous) === JSON.stringify(field) ? [] : [{ previous, current: field }];
  });
  return [...changes, ...[...fields.values()].map(previous => ({ previous, current: undefined }))];
}
