import { formatMinutes } from './format';

describe('formatMinutes', () => {
  it('shows minutes alone under an hour', () => {
    expect(formatMinutes(45)).toBe('45 min');
  });

  it('shows hours and minutes', () => {
    expect(formatMinutes(95)).toBe('1 h 35 min');
  });

  it('drops zero minutes', () => {
    expect(formatMinutes(120)).toBe('2 h');
  });
});
