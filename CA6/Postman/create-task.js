pm.test("POST returns 201 Created and JSON", function () {
    pm.response.to.have.status(201);
    pm.response.to.be.json;
});

pm.test("The new task has a positive integer ID and the trimmed title", function () {
    const task = pm.response.json();
    const submitted = JSON.parse(pm.request.body.raw);

    pm.expect(Number.isSafeInteger(task.id), "integer id").to.be.true;
    pm.expect(task.id).to.be.above(0);
    pm.expect(task.title).to.equal(submitted.title.trim());

    // Local to this run, so a later run cannot reuse an old ID.
    pm.variables.set("createdTask", JSON.stringify(task));
});
