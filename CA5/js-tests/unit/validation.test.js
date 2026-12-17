const { isValidEmail, validateRegistration } = require('../../src/main/resources/static/js/validation.js');

describe('isValidEmail', () => {
    test.each(['viewer@example.com', '  a.b+movies@example.co.uk  '])('accepts %p', (email) => {
        expect(isValidEmail(email)).toBe(true);
    });

    test.each(['', '   ', '@example.com', 'a@example', 'a@@example.com', 'a b@example.com', null, 12])(
        'rejects %p',
        (email) => {
            expect(isValidEmail(email)).toBe(false);
        }
    );
});

describe('validateRegistration', () => {
    const validForm = { displayName: 'Sam', email: 'sam@example.com', password: '12345678' };
    const nameError = 'Please enter your name.';
    const emailError = 'Please enter a valid email address.';
    const passwordError = 'Password must contain at least 8 characters.';

    test('accepts a complete form at the eight-character password boundary', () => {
        expect(validateRegistration(validForm)).toEqual({ isValid: true, errors: [] });
    });

    test.each([
        ['empty name', { displayName: '' }, nameError],
        ['whitespace-only name', { displayName: '   ' }, nameError],
        ['invalid email', { email: 'sam.example.com' }, emailError],
        ['seven-character password', { password: '1234567' }, passwordError]
    ])('reports a single error for %s', (_, changes, error) => {
        expect(validateRegistration({ ...validForm, ...changes })).toEqual({
            isValid: false,
            errors: [error]
        });
    });

    test('reports both missing fields on a partial form', () => {
        expect(validateRegistration({ email: validForm.email })).toEqual({
            isValid: false,
            errors: [nameError, passwordError]
        });
    });

    test.each([{}, null, undefined, { displayName: '', email: 'bad', password: 'short' }])(
        'returns all three errors for %p',
        (form) => {
            expect(validateRegistration(form)).toEqual({
                isValid: false,
                errors: [nameError, emailError, passwordError]
            });
        }
    );
});
