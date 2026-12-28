pm.test("GET returns 200 OK and JSON", function () {
    pm.response.to.have.status(200);
    pm.response.to.be.json;
});

pm.test("Tasks have unique positive integer IDs and nonblank titles", function () {
    const tasks = pm.response.json();
    pm.expect(tasks).to.be.an("array");
    const ids = new Set();

    tasks.forEach(function (task) {
        pm.expect(Number.isSafeInteger(task.id), "integer id").to.be.true;
        pm.expect(task.id).to.be.above(0);
        pm.expect(task.title).to.be.a("string");
        pm.expect(task.title.trim()).not.to.be.empty;
        ids.add(task.id);
    });
    pm.expect(ids.size, "unique IDs").to.equal(tasks.length);
});

// GET can also be sent on its own, including against an empty list.
const created = pm.variables.get("createdTask");
if (created) {
    pm.test("The list contains the exact task created in this run", function () {
        pm.expect(pm.response.json()).to.deep.include(JSON.parse(created));
    });
}
