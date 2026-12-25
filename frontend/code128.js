(function (global) {
	const patterns = [
		"11011001100", "11001101100", "11001100110", "10010011000", "10010001100",
		"10001001100", "10011001000", "10011000100", "10001100100", "11001001000",
		"11001000100", "11000100100", "10110011100", "10011011100", "10011001110",
		"10111001100", "10011101100", "10011100110", "11001110010", "11001011100",
		"11001001110", "11011100100", "11001110100", "11101101110", "11101001100",
		"11100101100", "11100100110", "11101100100", "11100110100", "11100110010",
		"11011011000", "11011000110", "11000110110", "10100011000", "10001011000",
		"10001000110", "10110001000", "10001101000", "10001100010", "11010001000",
		"11000101000", "11000100010", "10110111000", "10110001110", "10001101110",
		"10111011000", "10111000110", "10001110110", "11101110110", "11010001110",
		"11000101110", "11011101000", "11011100010", "11011101110", "11101011000",
		"11101000110", "11100010110", "11101101000", "11101100010", "11100011010",
		"11101111010", "11001000010", "11110001010", "10100110000", "10100001100",
		"10010110000", "10010000110", "10000101100", "10000100110", "10110010000",
		"10110000100", "10011010000", "10011000010", "10000110100", "10000110010",
		"11000010010", "11001010000", "11110111010", "11000010100", "10001111010",
		"10100111100", "10010111100", "10010011110", "10111100100", "10011110100",
		"10011110010", "11110100100", "11110010100", "11110010010", "11011011110",
		"11011110110", "11110110110", "10101111000", "10100011110", "10001011110",
		"10111101000", "10111100010", "11110101000", "11110100010", "10111011110",
		"10111101110", "11101011110", "11110101110", "11010000100", "11010010000",
		"11010011100", "1100011101011"
	];

	function encodeCode128B(value) {
		if (typeof value !== "string" || value.length === 0) {
			throw new TypeError("A barcode value is required.");
		}

		const dataCodes = Array.from(value, character => {
			const asciiCode = character.charCodeAt(0);
			if (asciiCode < 32 || asciiCode > 127) {
				throw new RangeError("Code 128 barcodes support ASCII values only.");
			}
			return asciiCode - 32;
		});

		let checksum = 104;
		dataCodes.forEach((code, index) => {
			checksum += code * (index + 1);
		});
		return [104, ...dataCodes, checksum % 103, 106];
	}

	function createCode128Svg(value) {
		const symbols = encodeCode128B(value);
		const bitPattern = symbols.map(code => patterns[code]).join("");
		const namespace = "http://www.w3.org/2000/svg";
		const moduleWidth = 2;
		const quietZone = 10;
		const height = 68;
		const width = (bitPattern.length + quietZone * 2) * moduleWidth;
		const svg = document.createElementNS(namespace, "svg");
		svg.setAttribute("viewBox", `0 0 ${width} ${height}`);
		svg.setAttribute("width", String(width));
		svg.setAttribute("height", String(height));
		svg.setAttribute("role", "img");
		svg.setAttribute("aria-label", `Code 128 barcode for ${value}`);
		svg.setAttribute("shape-rendering", "crispEdges");

		const background = document.createElementNS(namespace, "rect");
		background.setAttribute("width", String(width));
		background.setAttribute("height", String(height));
		background.setAttribute("fill", "#ffffff");
		svg.append(background);

		for (let index = 0; index < bitPattern.length; index++) {
			if (bitPattern[index] !== "1") continue;
			const bar = document.createElementNS(namespace, "rect");
			bar.setAttribute("x", String((index + quietZone) * moduleWidth));
			bar.setAttribute("y", "0");
			bar.setAttribute("width", String(moduleWidth));
			bar.setAttribute("height", String(height));
			bar.setAttribute("fill", "#17241f");
			svg.append(bar);
		}
		return svg;
	}

	global.SpideyyBarcode = { encodeCode128B, createCode128Svg };
	if (typeof module !== "undefined" && module.exports) {
		module.exports = global.SpideyyBarcode;
	}
})(globalThis);
