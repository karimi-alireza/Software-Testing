const movieCard = '[data-cy="movie-card"][data-title-id="arrival"]';
const watchlistItem = '[data-cy="watchlist-item"][data-title-id="arrival"]';
const detailsUrl = '/api/titles/arrival';

function expectPage(path) {
    cy.location('pathname').should((pathname) => {
        // Tomcat can append a session ID to the first redirect after login.
        expect(pathname.replace(/;jsessionid=[^/;]+$/i, '')).to.equal(path);
    });
}

function logIn(email, password) {
    expectPage('/login');
    cy.get('[data-cy="login-form"]').should('be.visible');
    cy.get('[data-cy="email-input"]').type(email);
    cy.get('[data-cy="password-input"]').type(password, { log: false });
    cy.get('[data-cy="login-submit"]').click();
    expectPage('/catalog');
    cy.contains('Hi, Sam').should('be.visible');
    cy.get('[data-cy="logout-button"]').should('be.visible');
}

function checkQuickView() {
    cy.intercept('GET', detailsUrl).as('details');
    cy.get(movieCard).find('[data-cy="details-button"]').click();
    cy.wait('@details').then(({ response }) => {
        expect(response.statusCode).to.equal(200);
        const title = response.body;
        expect(title).to.include({
            id: 'arrival',
            title: 'Arrival',
            releaseYear: 2016,
            creator: 'Denis Villeneuve'
        });
        expect(title.synopsis).to.be.a('string').and.not.be.empty;
        cy.get('[data-cy="dialog-title"]').should('be.visible').and('have.text', title.title);
        cy.get('[data-cy="dialog-director"]').should('be.visible').and('contain.text', title.creator);
        cy.get('[data-cy="dialog-synopsis"]').should('be.visible').and('have.text', title.synopsis);
        cy.get('[data-cy="dialog-meta"]').should('be.visible')
            .and('contain.text', title.contentType)
            .and('contain.text', title.genre)
            .and('contain.text', String(title.releaseYear))
            .and('contain.text', `${title.runtimeMinutes} min`)
            .and('contain.text', String(title.rating));
        cy.get('[data-cy="dialog-error"]').should('have.text', '');
    });
}

function expectCompleted() {
    expectPage('/watchlist');
    cy.get(watchlistItem).find('[data-cy="status-select"]')
        .should('be.visible').and('have.value', 'COMPLETED')
        .find('option:selected').should('have.text', 'Completed');
}

describe('ScreenLog', () => {
    it('registers, logs in, searches, views details, and updates a watchlist item', () => {
        const email = `viewer-${crypto.randomUUID()}@example.com`;
        const password = 'Movie night!';

        cy.visit('/register');
        cy.get('[data-cy="name-input"]').type('Sam');
        cy.get('[data-cy="email-input"]').type(email);
        cy.get('[data-cy="password-input"]').type(password, { log: false });
        cy.get('[data-cy="register-submit"]').click();
        expectPage('/catalog');
        cy.contains('Hi, Sam').should('be.visible');

        cy.get('[data-cy="logout-button"]').click();
        expectPage('/login');
        cy.visit('/watchlist');
        logIn(email, password);

        cy.get('[data-cy="search-input"]').type('Arrival');
        cy.get('[data-cy="search-submit"]').click();
        cy.location('search').should('include', 'q=Arrival');
        cy.get('[data-cy="movie-card"]').should('have.length', 1);
        cy.get(movieCard).should('be.visible').and('contain.text', 'Arrival');

        checkQuickView();
        cy.get('[data-cy="dialog-close"]').click();
        cy.get('[data-cy="dialog-title"]').should('not.be.visible');

        cy.get(movieCard).find('[data-cy="add-watchlist-button"]').click();
        cy.contains('Added to your watchlist.').should('be.visible');
        cy.get(movieCard).find('[data-cy="add-watchlist-button"]').should('be.disabled');
        cy.get('[data-cy="watchlist-link"]').click();
        expectPage('/watchlist');
        cy.get(watchlistItem).should('contain.text', 'Arrival').within(() => {
            cy.get('[data-cy="status-select"]').should('have.value', 'PLAN_TO_WATCH').select('COMPLETED');
            cy.get('[data-cy="save-status-button"]').click();
        });
        cy.contains('Watch status updated.').should('be.visible');
        cy.reload();
        expectCompleted();

        cy.get('[data-cy="logout-button"]').click();
        logIn(email, password);
        cy.get('[data-cy="watchlist-link"]').click();
        expectCompleted();
    });

    it('shows a Quick View error and clears it after a successful retry', () => {
        cy.visit('/catalog');
        cy.intercept({ method: 'GET', pathname: detailsUrl, times: 1 }, { statusCode: 500 }).as('failedDetails');
        cy.get(movieCard).find('[data-cy="details-button"]').click();
        cy.wait('@failedDetails').its('response.statusCode').should('equal', 500);
        cy.get('[data-cy="dialog-title"]').should('be.visible').and('have.text', 'Details unavailable');
        cy.get('[data-cy="dialog-error"]').should('be.visible').and('have.text', 'Could not load title details.');
        cy.get('[data-cy="dialog-close"]').click();

        // The retry must reach Spring Boot and replace the error with visible details.
        checkQuickView();
    });
});
