"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
var storage_1 = require("@libs/storage");
var Plugin = function () {
    function Plugin() {
        this.id = "demo";
        this.name = "Demo";
        this.site = "https://example.org/";
        this.version = "1.0.0";
    }
    // Reads its settings as LNReader plugins do, through its own storage.
    Plugin.prototype.parseChapter = function () {
        var storage = storage_1.storage;
        return Promise.resolve(storage.get("user") + "|" + storage.get("hideLocked"));
    };
    return Plugin;
}();
exports.default = new Plugin();
