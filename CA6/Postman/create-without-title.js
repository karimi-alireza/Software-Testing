pm.test("POST without a title returns 400 Bad Request and JSON", function () {
    pm.response.to.have.status(400);
    pm.response.to.be.json;
});

pm.test("The response explains that the title is required", function () {
    pm.expect(pm.response.json()).to.deep.equal({ error: "Title is required" });
});
