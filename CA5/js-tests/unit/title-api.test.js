const { fetchTitleDetails } = require('../../src/main/resources/static/js/title-api.js');

describe('fetchTitleDetails', () => {
    const options = { headers: { Accept: 'application/json' } };

    test('requests the title once and returns its parsed JSON', async () => {
        const title = { id: 'arrival', title: 'Arrival', releaseYear: 2016 };
        const json = jest.fn().mockResolvedValue(title);
        const fetch = jest.fn().mockResolvedValue({ ok: true, status: 200, json });

        await expect(fetchTitleDetails('arrival', fetch)).resolves.toEqual(title);

        expect(fetch).toHaveBeenCalledTimes(1);
        expect(fetch).toHaveBeenCalledWith('/api/titles/arrival', options);
        expect(json).toHaveBeenCalledTimes(1);
    });

    test('encodes the whole id as a single URL path segment', async () => {
        const fetch = jest.fn().mockResolvedValue({ ok: true, json: async () => ({}) });

        await fetchTitleDetails('a/b ?#%', fetch);

        expect(fetch).toHaveBeenCalledTimes(1);
        expect(fetch).toHaveBeenCalledWith('/api/titles/a%2Fb%20%3F%23%25', options);
    });

    test.each([
        [404, 'Title not found.'],
        [500, 'Could not load title details.']
    ])('rejects HTTP %i without reading the body as a title', async (status, message) => {
        const json = jest.fn();
        const fetch = jest.fn().mockResolvedValue({ ok: false, status, json });

        await expect(fetchTitleDetails('missing', fetch)).rejects.toThrow(message);

        expect(fetch).toHaveBeenCalledTimes(1);
        expect(json).not.toHaveBeenCalled();
    });

    test('propagates a network failure', async () => {
        const failure = new TypeError('Network unavailable');
        const fetch = jest.fn().mockRejectedValue(failure);

        await expect(fetchTitleDetails('arrival', fetch)).rejects.toBe(failure);
    });

    test('propagates a JSON parsing failure even after a successful HTTP response', async () => {
        const failure = new SyntaxError('Invalid JSON');
        const json = jest.fn().mockRejectedValue(failure);
        const fetch = jest.fn().mockResolvedValue({ ok: true, status: 200, json });

        await expect(fetchTitleDetails('arrival', fetch)).rejects.toBe(failure);
        expect(fetch).toHaveBeenCalledTimes(1);
        expect(json).toHaveBeenCalledTimes(1);
    });

    test.each(['', '   ', null, undefined, 42, {}])('rejects id %p before sending a request', async (id) => {
        const fetch = jest.fn();

        await expect(fetchTitleDetails(id, fetch)).rejects.toThrow('A title id is required.');
        expect(fetch).not.toHaveBeenCalled();
    });
});
