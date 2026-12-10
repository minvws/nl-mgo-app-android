var DicomApi = (function(exports) {
  "use strict";var __defProp = Object.defineProperty;
var __defNormalProp = (obj, key, value) => key in obj ? __defProp(obj, key, { enumerable: true, configurable: true, writable: true, value }) : obj[key] = value;
var __publicField = (obj, key, value) => __defNormalProp(obj, typeof key !== "symbol" ? key + "" : key, value);

  function getSafeConsoleMethod(method) {
    const consoleMethod = console?.[method];
    if (typeof consoleMethod === "function") {
      return consoleMethod.bind(console);
    }
    return () => {
    };
  }
  const consoleLogger = {
    debug: getSafeConsoleMethod("debug"),
    info: getSafeConsoleMethod("info"),
    warn: getSafeConsoleMethod("warn"),
    error: getSafeConsoleMethod("error")
  };
  const noop = () => {
  };
  const noopLogger = {
    debug: noop,
    info: noop,
    warn: noop,
    error: noop
  };
  function isPromise(value) {
    return typeof value === "object" && typeof value?.then === "function";
  }
  function createJsonApi(func, options = {}) {
    const parse2 = options.lossless ? losslessParse : (value) => JSON.parse(value);
    const stringify2 = options.lossless ? losslessStringify : JSON.stringify;
    const replaceUndefinedWithNull = (_key, value) => value === void 0 ? null : value;
    return function(...args) {
      const result = func(...args.map(parse2));
      if (isPromise(result)) {
        return result.then((value) => stringify2(value, replaceUndefinedWithNull));
      }
      return stringify2(result, replaceUndefinedWithNull);
    };
  }
  function isNullish(value) {
    return value === void 0 || value === null;
  }
  function isNonNullish(value) {
    return !isNullish(value);
  }
  function isInteger(value) {
    return INTEGER_REGEX.test(value);
  }
  const INTEGER_REGEX = /^-?[0-9]+$/;
  function isNumber(value) {
    return NUMBER_REGEX.test(value);
  }
  const NUMBER_REGEX = /^-?(?:0|[1-9]\d*)(?:\.\d+)?(?:[eE][+-]?\d+)?$/;
  function isSafeNumber(value, config) {
    if (isInteger(value)) {
      return Number.isSafeInteger(Number.parseInt(value, 10));
    }
    const num = Number.parseFloat(value);
    const parsed = String(num);
    if (value === parsed) {
      return true;
    }
    const valueDigits = extractSignificantDigits(value);
    const parsedDigits = extractSignificantDigits(parsed);
    if (valueDigits === parsedDigits) {
      return true;
    }
    return false;
  }
  let UnsafeNumberReason = /* @__PURE__ */ (function(UnsafeNumberReason2) {
    UnsafeNumberReason2["underflow"] = "underflow";
    UnsafeNumberReason2["overflow"] = "overflow";
    UnsafeNumberReason2["truncate_integer"] = "truncate_integer";
    UnsafeNumberReason2["truncate_float"] = "truncate_float";
    return UnsafeNumberReason2;
  })({});
  function getUnsafeNumberReason(value) {
    if (isSafeNumber(value)) {
      return void 0;
    }
    if (isInteger(value)) {
      return UnsafeNumberReason.truncate_integer;
    }
    const num = Number.parseFloat(value);
    if (!Number.isFinite(num)) {
      return UnsafeNumberReason.overflow;
    }
    if (num === 0) {
      return UnsafeNumberReason.underflow;
    }
    return UnsafeNumberReason.truncate_float;
  }
  function extractSignificantDigits(value) {
    const {
      start,
      end
    } = getSignificantDigitRange(value);
    const digits = value.substring(start, end);
    const dot = digits.indexOf(".");
    if (dot === -1) {
      return digits;
    }
    return digits.substring(0, dot) + digits.substring(dot + 1);
  }
  function getSignificantDigitRange(value) {
    let start = 0;
    if (value[0] === "-") {
      start++;
    }
    while (value[start] === "0" || value[start] === ".") {
      start++;
    }
    let end = value.lastIndexOf("e");
    if (end === -1) {
      end = value.lastIndexOf("E");
    }
    if (end === -1) {
      end = value.length;
    }
    while ((value[end - 1] === "0" || value[end - 1] === ".") && end > start) {
      end--;
    }
    return {
      start,
      end
    };
  }
  class LosslessNumber {
    constructor(value) {
      // numeric value as string
      // type information
      __publicField(this, "isLosslessNumber", true);
      if (!isNumber(value)) {
        throw new Error(`Invalid number (value: "${value}")`);
      }
      this.value = value;
    }
    /**
     * Get the value of the LosslessNumber as number or bigint.
     *
     * - a number is returned for safe numbers and decimal values that only lose some insignificant digits
     * - a bigint is returned for big integer numbers
     * - an Error is thrown for values that will overflow or underflow
     *
     * Note that you can implement your own strategy for conversion by just getting the value as string
     * via .toString(), and using util functions like isInteger, isSafeNumber, getUnsafeNumberReason,
     * and toSafeNumberOrThrow to convert it to a numeric value.
     */
    valueOf() {
      const unsafeReason = getUnsafeNumberReason(this.value);
      if (unsafeReason === void 0 || unsafeReason === UnsafeNumberReason.truncate_float) {
        return Number.parseFloat(this.value);
      }
      if (isInteger(this.value)) {
        return BigInt(this.value);
      }
      throw new Error(`Cannot safely convert to number: the value '${this.value}' would ${unsafeReason} and become ${Number.parseFloat(this.value)}`);
    }
    /**
     * Get the value of the LosslessNumber as string.
     */
    toString() {
      return this.value;
    }
    // Note: we do NOT implement a .toJSON() method, and you should not implement
    // or use that, it cannot safely turn the numeric value in the string into
    // stringified JSON since it has to be parsed into a number first.
  }
  function isLosslessNumber(value) {
    return value && typeof value === "object" && value.isLosslessNumber || false;
  }
  function parseLosslessNumber(value) {
    return new LosslessNumber(value);
  }
  function revive(json, reviver) {
    return reviveValue({
      "": json
    }, "", json, reviver);
  }
  function reviveValue(context, key, value, reviver) {
    if (Array.isArray(value)) {
      return reviver.call(context, key, reviveArray(value, reviver));
    }
    if (value && typeof value === "object" && !isLosslessNumber(value)) {
      return reviver.call(context, key, reviveObject(value, reviver));
    }
    return reviver.call(context, key, value);
  }
  function reviveObject(object, reviver) {
    for (const key of Object.keys(object)) {
      const value = reviveValue(object, key, object[key], reviver);
      if (value !== void 0) {
        object[key] = value;
      } else {
        delete object[key];
      }
    }
    return object;
  }
  function reviveArray(array, reviver) {
    for (let i = 0; i < array.length; i++) {
      array[i] = reviveValue(array, String(i), array[i], reviver);
    }
    return array;
  }
  function parse(text, reviver, options) {
    const optionsObj = typeof options === "function" ? {
      parseNumber: options
    } : options;
    const parseNumber2 = optionsObj?.parseNumber ?? parseLosslessNumber;
    const onDuplicateKey = optionsObj?.onDuplicateKey ?? throwDuplicateKey;
    let i = 0;
    const value = parseValue();
    expectValue(value);
    expectEndOfInput();
    return reviver ? revive(value, reviver) : value;
    function parseObject() {
      if (text.charCodeAt(i) === codeOpeningBrace) {
        i++;
        skipWhitespace();
        const object = {};
        let initial = true;
        while (i < text.length && text.charCodeAt(i) !== codeClosingBrace) {
          if (!initial) {
            eatComma();
            skipWhitespace();
          } else {
            initial = false;
          }
          const start = i;
          const key = parseString2();
          if (key === void 0) {
            throwObjectKeyExpected();
            return;
          }
          skipWhitespace();
          eatColon();
          const value2 = parseValue();
          if (value2 === void 0) {
            throwObjectValueExpected();
            return;
          }
          if (Object.prototype.hasOwnProperty.call(object, key) && !isDeepEqual(value2, object[key])) {
            const returnedValue = onDuplicateKey({
              key,
              position: start + 1,
              oldValue: object[key],
              newValue: value2
            });
            if (returnedValue !== void 0) {
              object[key] = returnedValue;
            }
          } else {
            object[key] = value2;
          }
        }
        if (text.charCodeAt(i) !== codeClosingBrace) {
          throwObjectKeyOrEndExpected();
        }
        i++;
        return object;
      }
    }
    function parseArray() {
      if (text.charCodeAt(i) === codeOpeningBracket) {
        i++;
        skipWhitespace();
        const array = [];
        let initial = true;
        while (i < text.length && text.charCodeAt(i) !== codeClosingBracket) {
          if (!initial) {
            eatComma();
          } else {
            initial = false;
          }
          const value2 = parseValue();
          expectArrayItem(value2);
          array.push(value2);
        }
        if (text.charCodeAt(i) !== codeClosingBracket) {
          throwArrayItemOrEndExpected();
        }
        i++;
        return array;
      }
    }
    function parseValue() {
      skipWhitespace();
      const value2 = parseString2() ?? parseNumeric() ?? parseObject() ?? parseArray() ?? parseKeyword("true", true) ?? parseKeyword("false", false) ?? parseKeyword("null", null);
      skipWhitespace();
      return value2;
    }
    function parseKeyword(name, value2) {
      if (text.slice(i, i + name.length) === name) {
        i += name.length;
        return value2;
      }
    }
    function skipWhitespace() {
      while (isWhitespace(text.charCodeAt(i))) {
        i++;
      }
    }
    function parseString2() {
      if (text.charCodeAt(i) === codeDoubleQuote) {
        i++;
        let result = "";
        while (i < text.length && text.charCodeAt(i) !== codeDoubleQuote) {
          if (text.charCodeAt(i) === codeBackslash) {
            const char = text[i + 1];
            const escapeChar = escapeCharacters[char];
            if (escapeChar !== void 0) {
              result += escapeChar;
              i++;
            } else if (char === "u") {
              if (isHex(text.charCodeAt(i + 2)) && isHex(text.charCodeAt(i + 3)) && isHex(text.charCodeAt(i + 4)) && isHex(text.charCodeAt(i + 5))) {
                result += String.fromCharCode(Number.parseInt(text.slice(i + 2, i + 6), 16));
                i += 5;
              } else {
                throwInvalidUnicodeCharacter(i);
              }
            } else {
              throwInvalidEscapeCharacter(i);
            }
          } else {
            if (isValidStringCharacter(text.charCodeAt(i))) {
              result += text[i];
            } else {
              throwInvalidCharacter(text[i]);
            }
          }
          i++;
        }
        expectEndOfString();
        i++;
        return result;
      }
    }
    function parseNumeric() {
      const start = i;
      if (text.charCodeAt(i) === codeMinus) {
        i++;
        expectDigit(start);
      }
      if (text.charCodeAt(i) === codeZero) {
        i++;
      } else if (isNonZeroDigit(text.charCodeAt(i))) {
        i++;
        while (isDigit(text.charCodeAt(i))) {
          i++;
        }
      }
      if (text.charCodeAt(i) === codeDot) {
        i++;
        expectDigit(start);
        while (isDigit(text.charCodeAt(i))) {
          i++;
        }
      }
      if (text.charCodeAt(i) === codeLowercaseE || text.charCodeAt(i) === codeUppercaseE) {
        i++;
        if (text.charCodeAt(i) === codeMinus || text.charCodeAt(i) === codePlus) {
          i++;
        }
        expectDigit(start);
        while (isDigit(text.charCodeAt(i))) {
          i++;
        }
      }
      if (i > start) {
        return parseNumber2(text.slice(start, i));
      }
    }
    function eatComma() {
      if (text.charCodeAt(i) !== codeComma) {
        throw new SyntaxError(`Comma ',' expected after value ${gotAt()}`);
      }
      i++;
    }
    function eatColon() {
      if (text.charCodeAt(i) !== codeColon) {
        throw new SyntaxError(`Colon ':' expected after property name ${gotAt()}`);
      }
      i++;
    }
    function expectValue(value2) {
      if (value2 === void 0) {
        throw new SyntaxError(`JSON value expected ${gotAt()}`);
      }
    }
    function expectArrayItem(value2) {
      if (value2 === void 0) {
        throw new SyntaxError(`Array item expected ${gotAt()}`);
      }
    }
    function expectEndOfInput() {
      if (i < text.length) {
        throw new SyntaxError(`Expected end of input ${gotAt()}`);
      }
    }
    function expectDigit(start) {
      if (!isDigit(text.charCodeAt(i))) {
        const numSoFar = text.slice(start, i);
        throw new SyntaxError(`Invalid number '${numSoFar}', expecting a digit ${gotAt()}`);
      }
    }
    function expectEndOfString() {
      if (text.charCodeAt(i) !== codeDoubleQuote) {
        throw new SyntaxError(`End of string '"' expected ${gotAt()}`);
      }
    }
    function throwObjectKeyExpected() {
      throw new SyntaxError(`Quoted object key expected ${gotAt()}`);
    }
    function throwDuplicateKey(_ref) {
      let {
        key,
        position
      } = _ref;
      throw new SyntaxError(`Duplicate key '${key}' encountered at position ${position}`);
    }
    function throwObjectKeyOrEndExpected() {
      throw new SyntaxError(`Quoted object key or end of object '}' expected ${gotAt()}`);
    }
    function throwArrayItemOrEndExpected() {
      throw new SyntaxError(`Array item or end of array ']' expected ${gotAt()}`);
    }
    function throwInvalidCharacter(char) {
      throw new SyntaxError(`Invalid character '${char}' ${pos()}`);
    }
    function throwInvalidEscapeCharacter(start) {
      const chars = text.slice(start, start + 2);
      throw new SyntaxError(`Invalid escape character '${chars}' ${pos()}`);
    }
    function throwObjectValueExpected() {
      throw new SyntaxError(`Object value expected after ':' ${pos()}`);
    }
    function throwInvalidUnicodeCharacter(start) {
      const chars = text.slice(start, start + 6);
      throw new SyntaxError(`Invalid unicode character '${chars}' ${pos()}`);
    }
    function pos() {
      return `at position ${i}`;
    }
    function got() {
      return i < text.length ? `but got '${text[i]}'` : "but reached end of input";
    }
    function gotAt() {
      return `${got()} ${pos()}`;
    }
  }
  function isWhitespace(code) {
    return code === codeSpace || code === codeNewline || code === codeTab || code === codeReturn;
  }
  function isHex(code) {
    return code >= codeZero && code <= codeNine || code >= codeUppercaseA && code <= codeUppercaseF || code >= codeLowercaseA && code <= codeLowercaseF;
  }
  function isDigit(code) {
    return code >= codeZero && code <= codeNine;
  }
  function isNonZeroDigit(code) {
    return code >= codeOne && code <= codeNine;
  }
  function isValidStringCharacter(code) {
    return code >= 32 && code <= 1114111;
  }
  function isDeepEqual(a, b) {
    if (a === b) {
      return true;
    }
    if (Array.isArray(a) && Array.isArray(b)) {
      return a.length === b.length && a.every((item, index) => isDeepEqual(item, b[index]));
    }
    if (isObject(a) && isObject(b)) {
      const keys = [.../* @__PURE__ */ new Set([...Object.keys(a), ...Object.keys(b)])];
      return keys.every((key) => isDeepEqual(a[key], b[key]));
    }
    return false;
  }
  function isObject(value) {
    return typeof value === "object" && value !== null;
  }
  const escapeCharacters = {
    '"': '"',
    "\\": "\\",
    "/": "/",
    b: "\b",
    f: "\f",
    n: "\n",
    r: "\r",
    t: "	"
    // note that \u is handled separately in parseString()
  };
  const codeBackslash = 92;
  const codeOpeningBrace = 123;
  const codeClosingBrace = 125;
  const codeOpeningBracket = 91;
  const codeClosingBracket = 93;
  const codeSpace = 32;
  const codeNewline = 10;
  const codeTab = 9;
  const codeReturn = 13;
  const codeDoubleQuote = 34;
  const codePlus = 43;
  const codeMinus = 45;
  const codeZero = 48;
  const codeOne = 49;
  const codeNine = 57;
  const codeComma = 44;
  const codeDot = 46;
  const codeColon = 58;
  const codeUppercaseA = 65;
  const codeLowercaseA = 97;
  const codeUppercaseE = 69;
  const codeLowercaseE = 101;
  const codeUppercaseF = 70;
  const codeLowercaseF = 102;
  function stringify(value, replacer, space, numberStringifiers) {
    const resolvedSpace = resolveSpace(space);
    const replacedValue = typeof replacer === "function" ? replacer.call({
      "": value
    }, "", value) : value;
    return stringifyValue(replacedValue, "");
    function stringifyValue(value2, indent) {
      if (Array.isArray(numberStringifiers)) {
        const stringifier = numberStringifiers.find((item) => item.test(value2));
        if (stringifier) {
          const str = stringifier.stringify(value2);
          if (typeof str !== "string" || !isNumber(str)) {
            throw new Error(`Invalid JSON number: output of a number stringifier must be a string containing a JSON number (output: ${str})`);
          }
          return str;
        }
      }
      if (typeof value2 === "boolean" || typeof value2 === "number" || typeof value2 === "string" || value2 === null || value2 instanceof Date || value2 instanceof Boolean || value2 instanceof Number || value2 instanceof String) {
        return JSON.stringify(value2);
      }
      if (value2?.isLosslessNumber) {
        return value2.toString();
      }
      if (typeof value2 === "bigint") {
        return value2.toString();
      }
      if (Array.isArray(value2)) {
        return stringifyArray(value2, indent);
      }
      if (value2 && typeof value2 === "object") {
        return stringifyObject(value2, indent);
      }
      return void 0;
    }
    function stringifyArray(array, indent) {
      if (array.length === 0) {
        return "[]";
      }
      const childIndent = resolvedSpace ? indent + resolvedSpace : void 0;
      let str = resolvedSpace ? "[\n" : "[";
      for (let i = 0; i < array.length; i++) {
        const item = typeof replacer === "function" ? replacer.call(array, String(i), array[i]) : array[i];
        if (resolvedSpace) {
          str += childIndent;
        }
        if (typeof item !== "undefined" && typeof item !== "function") {
          str += stringifyValue(item, childIndent);
        } else {
          str += "null";
        }
        if (i < array.length - 1) {
          str += resolvedSpace ? ",\n" : ",";
        }
      }
      str += resolvedSpace ? `
${indent}]` : "]";
      return str;
    }
    function stringifyObject(object, indent) {
      if (typeof object.toJSON === "function") {
        return stringify(object.toJSON(), replacer, space, void 0);
      }
      const keys = Array.isArray(replacer) ? replacer.map(String) : Object.keys(object);
      if (keys.length === 0) {
        return "{}";
      }
      const childIndent = resolvedSpace ? indent + resolvedSpace : void 0;
      let first = true;
      let str = resolvedSpace ? "{\n" : "{";
      for (const key of keys) {
        const value2 = typeof replacer === "function" ? replacer.call(object, key, object[key]) : object[key];
        if (includeProperty(key, value2)) {
          if (first) {
            first = false;
          } else {
            str += resolvedSpace ? ",\n" : ",";
          }
          const keyStr = JSON.stringify(key);
          str += resolvedSpace ? `${childIndent + keyStr}: ` : `${keyStr}:`;
          str += stringifyValue(value2, childIndent);
        }
      }
      str += resolvedSpace ? `
${indent}}` : "}";
      return str;
    }
    function includeProperty(_key, value2) {
      return typeof value2 !== "undefined" && typeof value2 !== "function" && typeof value2 !== "symbol";
    }
  }
  function resolveSpace(space) {
    if (typeof space === "number") {
      return " ".repeat(space);
    }
    if (typeof space === "string" && space !== "") {
      return space;
    }
    return void 0;
  }
  function losslessParse(text) {
    if (typeof text !== "string") {
      throw new Error("Input is not a (JSON) string");
    }
    return parse(text);
  }
  const losslessStringify = stringify;
  const parseInteger = (value) => parseInt(value);
  const parseNumber = (value) => Number(value);
  const parseString = (value) => String(value);
  const primitiveVrParserMap = {
    CS: parseString,
    // Code String
    PN: parseString,
    // Person Name
    DS: parseNumber,
    // Decimal String
    IS: parseInteger,
    // Integer String
    LO: parseString,
    // Long String
    LT: parseString,
    // Long Text
    SH: parseString,
    // Short String
    UI: parseString,
    // Unique Identifier (UID)
    DA: parseString,
    // Date
    TM: parseString,
    // Time
    US: parseNumber,
    // Unsigned Short
    SS: parseNumber,
    // Signed Short
    FL: parseNumber,
    // Floating Point Single
    FD: parseNumber
    // Floating Point Double
  };
  function hasValue(value) {
    return isNonNullish(value) && value !== "";
  }
  function parseDicomValue(rawValues, fieldConfig) {
    const parser = primitiveVrParserMap[fieldConfig.vr];
    const validValues = rawValues.filter(hasValue);
    if (!validValues?.length) {
      return void 0;
    }
    return fieldConfig.multiple ? validValues.map((value) => parser(value)) : parser(validValues[0]);
  }
  function parseDicomDataset(dataset, config) {
    const result = {};
    for (const [tag, fieldConfig] of Object.entries(config)) {
      const values = dataset[tag]?.Value;
      if (!values?.length) {
        continue;
      }
      const parsed = parseDicomValue(values, fieldConfig);
      if (isNullish(parsed)) {
        continue;
      }
      const key = fieldConfig.name;
      result[key] = parsed;
    }
    return result;
  }
  const identifiersConfig = {
    "0020000D": { name: "studyInstanceUid", vr: "UI" },
    "0020000E": { name: "seriesInstanceUid", vr: "UI" },
    "00080018": { name: "sopInstanceUid", vr: "UI" }
  };
  function parseIdentifiers(dataset) {
    return parseDicomDataset(dataset, identifiersConfig);
  }
  function buildStudies(dataset, options) {
    const { studyConfig: studyConfig2, serieConfig: serieConfig2, instanceConfig: instanceConfig2, log = noopLogger } = options;
    const studyMap = /* @__PURE__ */ new Map();
    for (const record of dataset) {
      const { studyInstanceUid, seriesInstanceUid, sopInstanceUid } = parseIdentifiers(record);
      if (!studyInstanceUid) {
        log.warn("Skipping record without a study instance uid", record);
        continue;
      }
      if (!studyMap.has(studyInstanceUid)) {
        const study = parseDicomDataset(record, studyConfig2);
        studyMap.set(studyInstanceUid, {
          study: { ...study, uuid: studyInstanceUid, series: [] },
          seriesMap: /* @__PURE__ */ new Map()
        });
      }
      const entry = studyMap.get(studyInstanceUid);
      if (!seriesInstanceUid) {
        log.warn("Skipping record without a series instance uid", record);
        continue;
      }
      if (!entry.seriesMap.has(seriesInstanceUid)) {
        const series = parseDicomDataset(record, serieConfig2);
        const serie = { ...series, uuid: seriesInstanceUid, instances: [] };
        entry.seriesMap.set(seriesInstanceUid, serie);
        entry.study.series.push(serie);
      }
      if (sopInstanceUid) {
        const instance = { uuid: sopInstanceUid, ...parseDicomDataset(record, instanceConfig2) };
        entry.seriesMap.get(seriesInstanceUid).instances.push(instance);
      }
    }
    return Array.from(studyMap.values()).map(({ study }) => study);
  }
  const studyConfig = {
    "00081030": { name: "description", vr: "LO" }
  };
  const serieConfig = {
    // ── General Series Module (PS3.3 C.7.3.1) ──────────────────────────────
    // Series-level grouping: ordered subset of a study. Modality drives
    // viewer chrome (windowing presets, cine controls, ...); BodyPartExamined
    // is useful as a series subtitle.
    "00080060": { name: "modality", vr: "CS" },
    // seriesDescription feeds the viewer title; renamed from description to
    // avoid collision with the viewer-level description field.
    "0008103E": { name: "seriesDescription", vr: "LO" },
    "00180015": { name: "bodyPartExamined", vr: "CS" }
  };
  const instanceConfig = {
    // ── SOP Common Module (PS3.3 C.12.1) ───────────────────────────────────
    // Identifies the DICOM object itself. `SopClassUid` is the primary
    // discriminator for what kind of payload this is (CT image, KOS
    // document, encapsulated PDF, ...).
    "00080016": { name: "sopClassUid", vr: "UI" },
    // ── General Image Module (PS3.3 C.7.6.1) ───────────────────────────────
    // Instance-level metadata. AcquisitionDate/Time is when the modality
    // captured the image; ContentDate/Time is when this IOD was finalised
    // (they usually agree but can differ for derived/processed images).
    // ImageComments is free text used as a viewer title fallback.
    "00204000": { name: "imageComments", vr: "LT" },
    "00080008": { name: "imageType", vr: "CS", multiple: true },
    // ── Multi-frame Module (PS3.3 C.7.6.6) ─────────────────────────────────
    // Distinguishes a multi-frame enhanced SOP (one instance, N frames)
    // from a classic single-frame SOP (N instances). The representative
    // frame is the source equipment's hint for which frame to use as a
    // thumbnail;
    "00280008": { name: "numberOfFrames", vr: "IS" },
    "00286010": { name: "representativeFrameNumber", vr: "US" },
    // ── Content Identification Macro (PS3.3 10.9)     ──────────────────────────
    // Human-readable content description set by the producing application.
    // The UI prefers this over `ImageComments` when both are present.
    "00700081": { name: "contentDescription", vr: "LO" },
    "00080023": { name: "contentDate", vr: "DA" },
    "00080033": { name: "contentTime", vr: "TM" }
  };
  function buildDicomStudy(metadata, options) {
    const log = options?.log ?? consoleLogger;
    const studies = buildStudies(metadata, { studyConfig, serieConfig, instanceConfig, log });
    if (studies.length === 0) {
      log.error("No studies found in metadata");
      throw new Error("No studies found in metadata");
    }
    if (studies.length !== 1) {
      log.error("Expected 1 study, got " + studies.length);
    }
    return studies[0];
  }
  function buildRenderUrl(baseUrl, identifiers, frameNumber) {
    const trimmed = baseUrl.replace(/\/$/, "");
    const { studyInstanceUid, seriesInstanceUid, sopInstanceUid } = identifiers;
    return `${trimmed}/studies/${studyInstanceUid}/series/${seriesInstanceUid}/instances/${sopInstanceUid}${frameNumber ? `/frames/${frameNumber}` : ""}/rendered`;
  }
  function buildRenderUrls(instance, options) {
    const { baseUrl, ...identifiers } = options;
    const multiFrame = Boolean(instance.numberOfFrames && instance.numberOfFrames > 1);
    const representativeFrameNumber = instance.representativeFrameNumber ?? 1;
    const renderUrl = buildRenderUrl(baseUrl, identifiers, multiFrame ? representativeFrameNumber : void 0);
    const thumbnailUrl = `${renderUrl}?viewport=${encodeURIComponent("128,128")}`;
    const frameUrls = multiFrame ? Array.from({ length: instance.numberOfFrames }, (_, index) => buildRenderUrl(baseUrl, identifiers, index + 1)) : void 0;
    return { renderUrl, thumbnailUrl, frameUrls };
  }
  function buildSerieTitleAndDescription(serie) {
    const { seriesDescription, modality, bodyPartExamined } = serie;
    return {
      title: `${modality ? modality : ""}${modality && seriesDescription ? " - " : ""}${seriesDescription ?? ""}`,
      description: bodyPartExamined ?? "onbekend"
    };
  }
  function buildDicomViewerStudy(metadata, options) {
    const { sourceUrl, log = consoleLogger } = options;
    const { uuid, series, description } = buildDicomStudy(metadata, { log });
    const baseUrl = sourceUrl.replace(/\/studies\/.*$/, "");
    return {
      uuid,
      description,
      series: series.map((serie) => {
        const numInstances = serie.instances.length;
        return {
          uuid: serie.uuid,
          ...buildSerieTitleAndDescription(serie),
          instances: serie.instances.map((instance, index) => {
            const date = `${instance.contentDate ?? ""} ${instance.contentTime ?? ""}`.trim();
            return {
              uuid: instance.uuid,
              title: `Image ${index + 1} of ${numInstances}`,
              description: date.length > 0 ? date : null,
              preferredFrameNumber: instance.representativeFrameNumber,
              numberOfFrames: instance.numberOfFrames,
              ...buildRenderUrls(instance, {
                baseUrl,
                studyInstanceUid: uuid,
                seriesInstanceUid: serie.uuid,
                sopInstanceUid: instance.uuid
              })
            };
          })
        };
      })
    };
  }
  const buildDicomStudyJson = createJsonApi(buildDicomStudy);
  const buildDicomViewerStudyJson = createJsonApi(buildDicomViewerStudy);
  exports.buildDicomStudy = buildDicomStudy;
  exports.buildDicomStudyJson = buildDicomStudyJson;
  exports.buildDicomViewerStudy = buildDicomViewerStudy;
  exports.buildDicomViewerStudyJson = buildDicomViewerStudyJson;
  Object.defineProperty(exports, Symbol.toStringTag, { value: "Module" });
  return exports;
})({});
