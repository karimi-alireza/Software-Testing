import React from 'react';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import LoginForm from '../../js/react/LoginForm';

describe('LoginForm component', () => {
    test('shows the labeled inputs and login button', () => {
        render(<LoginForm />);

        expect(screen.getByRole('textbox', { name: 'Email' })).toBeVisible();
        expect(screen.getByLabelText('Password')).toBeVisible();
        expect(screen.getByLabelText('Password')).toHaveAttribute('type', 'password');
        expect(screen.getByRole('button', { name: 'Log in' })).toBeVisible();
    });

    test('submits the entered credentials once, only after the user clicks Log in', async () => {
        const user = userEvent.setup();
        const onSubmit = jest.fn();
        render(<LoginForm onSubmit={onSubmit} />);
        const email = screen.getByLabelText('Email');
        const password = screen.getByLabelText('Password');

        await user.type(email, 'sam@example.com');
        await user.type(password, 'Movie night!');
        expect(email).toHaveValue('sam@example.com');
        expect(password).toHaveValue('Movie night!');
        expect(onSubmit).not.toHaveBeenCalled();

        await user.click(screen.getByRole('button', { name: 'Log in' }));

        expect(onSubmit).toHaveBeenCalledTimes(1);
        expect(onSubmit).toHaveBeenCalledWith({ email: 'sam@example.com', password: 'Movie night!' });
    });

    test.each([
        ['both fields', '', ''],
        ['the email', '', 'Movie night!'],
        ['the password', 'sam@example.com', '']
    ])('prevents submission with %s missing', async (_, email, password) => {
        const user = userEvent.setup();
        const onSubmit = jest.fn();
        render(<LoginForm onSubmit={onSubmit} />);

        if (email) await user.type(screen.getByLabelText('Email'), email);
        if (password) await user.type(screen.getByLabelText('Password'), password);
        await user.click(screen.getByRole('button', { name: 'Log in' }));

        expect(onSubmit).not.toHaveBeenCalled();
    });
});
