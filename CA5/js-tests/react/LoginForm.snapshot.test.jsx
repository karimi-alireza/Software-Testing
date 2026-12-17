import React from 'react';
import renderer from 'react-test-renderer';
import LoginForm from '../../js/react/LoginForm';

test('matches the initial LoginForm snapshot', () => {
    const form = renderer.create(<LoginForm />);
    expect(form.toJSON()).toMatchSnapshot();
});
