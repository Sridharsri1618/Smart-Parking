const assert = require("node:assert/strict");
const { readFileSync } = require("node:fs");
const { join } = require("node:path");
const test = require("node:test");

const html = readFileSync(join(__dirname, "index.html"), "utf8");
const app = readFileSync(join(__dirname, "app.js"), "utf8");
const css = readFileSync(join(__dirname, "styles.css"), "utf8");

test("all frontend element selectors resolve to a unique page element", () => {
	const ids = [...html.matchAll(/\bid="([^"]+)"/g)].map(match => match[1]);
	assert.equal(new Set(ids).size, ids.length, "HTML element IDs must be unique");
	for (const match of app.matchAll(/document\.querySelector\("#([^"]+)"\)/g)) {
		assert.ok(ids.includes(match[1]), `Missing HTML element with id "${match[1]}"`);
	}
});

test("all client-side page routes have their own view", () => {
	for (const page of ["login", "home", "booking", "payment", "history", "about", "admin"]) {
		assert.ok(idsContain(`id="${page}-page"`), `Missing ${page} page view`);
	}
});

test("uses a clean light theme with forest-green primary actions", () => {
	assert.match(css, /color-scheme:\s*light;/);
	assert.match(css, /--bg:\s*#f4f6f5;/);
	assert.match(css, /--surface:\s*#ffffff;/);
	assert.match(css, /--primary:\s*#216e45;/);
	assert.match(css, /\.panel\s*\{[^}]*background:\s*var\(--surface\)/);
	assert.match(css, /\.button-primary\s*\{[^}]*background:\s*var\(--primary\)/);
	assert.match(html, /<meta name="theme-color" content="#f4f6f5">/);
});

function idsContain(markup) {
	return html.includes(markup);
}
