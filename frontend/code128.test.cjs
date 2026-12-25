const assert = require("node:assert/strict");
const test = require("node:test");
const { createCode128Svg, encodeCode128B } = require("./code128.js");

test("encodes Code 128B data with the standard start, checksum, and stop codes", () => {
	assert.deepEqual(encodeCode128B("A"), [104, 33, 34, 106]);
	assert.equal(encodeCode128B("VEL-A-01").at(-1), 106);
});

test("rejects empty and non-ASCII barcode values", () => {
	assert.throws(() => encodeCode128B(""), TypeError);
	assert.throws(() => encodeCode128B("Vélachery"), RangeError);
});

test("creates an accessible SVG with black bars for a scannable barcode", () => {
	class TestElement {
		constructor(name) {
			this.name = name;
			this.attributes = {};
			this.children = [];
		}

		setAttribute(name, value) {
			this.attributes[name] = value;
		}

		append(child) {
			this.children.push(child);
		}
	}

	global.document = {
		createElementNS: (_namespace, name) => new TestElement(name)
	};

	const barcode = createCode128Svg("VEL-A-01");
	assert.equal(barcode.name, "svg");
	assert.equal(barcode.attributes.role, "img");
	assert.match(barcode.attributes["aria-label"], /VEL-A-01/);
	assert.ok(barcode.children.filter(child => child.name === "rect").length > 1);
});
