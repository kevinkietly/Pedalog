import { addDays, mondayOf, parseIsoDate, toIsoDate } from './week';

describe('week helpers', () => {
  it('round-trips ISO dates in local time', () => {
    expect(toIsoDate(parseIsoDate('2026-03-09'))).toBe('2026-03-09');
    expect(parseIsoDate('2026-12-14').getHours()).toBe(0);
  });

  it('adds days across month and year ends', () => {
    expect(addDays('2026-12-28', 7)).toBe('2027-01-04');
    expect(addDays('2026-03-02', -7)).toBe('2026-02-23');
  });

  it('finds the Monday of a week', () => {
    expect(mondayOf('2026-12-14')).toBe('2026-12-14'); // Monday
    expect(mondayOf('2026-12-17')).toBe('2026-12-14'); // Thursday
    expect(mondayOf('2026-12-20')).toBe('2026-12-14'); // Sunday
    expect(mondayOf('2027-01-01')).toBe('2026-12-28'); // Friday, previous year
  });
});
