#!/usr/bin/env python3
"""Minimal Android binary resource toolchain (no aapt2 required).

Writes AndroidManifest.xml as binary XML (AXML) and resources.arsc from a
plain XML manifest + a small resource description, so an APK can be assembled
on an aarch64 host with nothing but a JDK.
"""
import struct

RES_STRING_POOL_TYPE = 0x0001
RES_TABLE_TYPE = 0x0002
RES_XML_TYPE = 0x0003
RES_XML_START_NAMESPACE_TYPE = 0x0100
RES_XML_END_NAMESPACE_TYPE = 0x0101
RES_XML_START_ELEMENT_TYPE = 0x0102
RES_XML_END_ELEMENT_TYPE = 0x0103
RES_XML_CDATA_TYPE = 0x0104
RES_XML_RESOURCE_MAP_TYPE = 0x0180
RES_TABLE_PACKAGE_TYPE = 0x0200
RES_TABLE_TYPE_TYPE = 0x0201
RES_TABLE_TYPE_SPEC_TYPE = 0x0202

TYPE_NULL = 0x00
TYPE_REFERENCE = 0x01
TYPE_STRING = 0x03
TYPE_INT_DEC = 0x10
TYPE_INT_HEX = 0x11
TYPE_INT_BOOLEAN = 0x12
TYPE_INT_COLOR_ARGB8 = 0x1c

UTF8_FLAG = 1 << 8
NO_ENTRY = 0xFFFFFFFF


def align4(n):
    return (n + 3) & ~3


class StringPool:
    def __init__(self):
        self.strings = []
        self._index = {}

    def add(self, s):
        i = self._index.get(s)
        if i is None:
            i = len(self.strings)
            self.strings.append(s)
            self._index[s] = i
        return i

    def get(self, s):
        return self._index.get(s, -1)

    def __len__(self):
        return len(self.strings)

    def build(self):
        data = bytearray()
        offsets = []
        for s in self.strings:
            offsets.append(len(data))
            raw = s.encode("utf-8")
            chars = len(s.encode("utf-16-le")) // 2
            if chars > 0x7F:
                data.append(((chars >> 8) & 0x7F) | 0x80)
                data.append(chars & 0xFF)
            else:
                data.append(chars)
            if len(raw) > 0x7F:
                data.append(((len(raw) >> 8) & 0x7F) | 0x80)
                data.append(len(raw) & 0xFF)
            else:
                data.append(len(raw))
            data.extend(raw)
            data.append(0)
        while len(data) % 4:
            data.append(0)
        header_size = 28
        strings_start = header_size + 4 * len(self.strings)
        size = strings_start + len(data)
        out = bytearray()
        out += struct.pack(
            "<HHIIIIII",
            RES_STRING_POOL_TYPE,
            header_size,
            size,
            len(self.strings),
            0,
            UTF8_FLAG,
            strings_start,
            0,
        )
        for o in offsets:
            out += struct.pack("<I", o)
        out += data
        return bytes(out)


# ---------------------------------------------------------------- AXML ------
class AxmlBuilder:
    def __init__(self, android_attrs):
        self.attrs = android_attrs  # name -> resource id
        self.pool = StringPool()
        self.uri = self.pool.add("http://schemas.android.com/apk/res/android")
        self.prefix = self.pool.add("android")
        self.nodes = []
        self.attr_names = []  # (string_index, res_id)

    # value typing -----------------------------------------------------------
    def _typed(self, name, value):
        if value is None:
            return (TYPE_NULL, 0, NO_ENTRY)
        v = str(value).strip()
        if v in ("true", "false"):
            return (TYPE_INT_BOOLEAN, 0xFFFFFFFF if v == "true" else 0, NO_ENTRY)
        if v.startswith("@android:"):
            key = v[len("@android:"):]
            if key.startswith("style/"):
                key = key[len("style/"):].replace(".", "_")
            elif key.startswith("drawable/"):
                key = key[len("drawable/"):]
            rid = self.attrs.get(key)
            if rid is None:
                raise KeyError("unknown framework resource " + v)
            return (TYPE_REFERENCE, rid, NO_ENTRY)
        if v.startswith("0x"):
            return (TYPE_INT_HEX, int(v, 16), NO_ENTRY)
        if v.startswith("@") and not v.startswith("@{"):
            raise KeyError("app resource reference must be resolved by the caller: " + v)
        if v and (v.isdigit() or (v[0] == "-" and v[1:].isdigit())):
            return (TYPE_INT_DEC, int(v) & 0xFFFFFFFF, NO_ENTRY)
        idx = self.pool.add(v)
        return (TYPE_STRING, idx, idx)

    def _attr_chunk(self, ns_idx, name_idx, res_id, typed, raw):
        dt, data, raw_idx = typed
        out = bytearray()
        out += struct.pack("<III", ns_idx & 0xFFFFFFFF, name_idx, raw_idx & 0xFFFFFFFF)
        out += struct.pack("<HBBI", 8, 0, dt, data & 0xFFFFFFFF)
        return bytes(out)

    def start_element(self, el, attrs):
        name_idx = self.pool.add(el)
        body = b"".join(self._attr_chunk(ns, n, r, t, raw)
                        for (ns, n, r, t, raw) in attrs)
        size = 16 + 20 + len(body)
        out = bytearray()
        out += struct.pack("<HHI", RES_XML_START_ELEMENT_TYPE, 16, size)
        out += struct.pack("<II", 1, 0xFFFFFFFF)          # lineNumber, comment
        out += struct.pack("<IIHHHHHH", 0xFFFFFFFF, name_idx, 20, 20,
                           len(attrs), 0, 0, 0)
        out += body
        return bytes(out)

    def end_element(self, name):
        name_idx = self.pool.get(name)
        out = bytearray()
        out += struct.pack("<HHI", RES_XML_END_ELEMENT_TYPE, 16, 24)
        out += struct.pack("<II", 1, 0xFFFFFFFF)
        out += struct.pack("<II", 0xFFFFFFFF, name_idx)
        return bytes(out)

    def namespace(self, kind):
        out = bytearray()
        out += struct.pack("<HHI", kind, 16, 24)
        out += struct.pack("<II", 1, 0xFFFFFFFF)
        out += struct.pack("<II", self.prefix, self.uri)
        return bytes(out)


def build_axml(root, android_attrs, resolve_app_ref=None):
    """root: dict tree {tag, attrs:[(name, value)], children:[...]}"""
    b = AxmlBuilder(android_attrs)
    body = bytearray()

    def walk(node, is_root=False):
        b.pool.add(node["tag"])  # ensure element names registered early
        attrs_chunks = []
        for (aname, avalue) in node.get("attrs", []):
            if aname.startswith("xmlns:"):
                continue
            ns = 0xFFFFFFFF
            name = aname
            if aname.startswith("android:"):
                ns = b.uri
                name = aname[len("android:"):]
            nidx = b.pool.add(name)
            if ns != 0xFFFFFFFF:
                rid = android_attrs.get(name)
                if rid is None:
                    raise KeyError("unknown android attribute: " + name)
                b.attr_names.append((nidx, rid))
            else:
                b.attr_names.append((nidx, 0))
            if avalue.startswith("@") and not avalue.startswith("@android:"):
                rid = resolve_app_ref(avalue[1:])
                typed = (TYPE_REFERENCE, rid, NO_ENTRY)
            else:
                typed = b._typed(aname, avalue)
            attrs_chunks.append((ns, nidx, 0, typed, None))
        node_chunks = b.start_element(node["tag"], attrs_chunks)
        node["_start"] = node_chunks
        node["_name"] = node["tag"]
        return node_chunks

    # first pass: register all names/values so the string pool is stable
    def collect(node):
        b.pool.add(node["tag"])
        for (aname, avalue) in node.get("attrs", []):
            if aname.startswith("xmlns:"):
                continue
            name = aname[len("android:"):] if aname.startswith("android:") else aname
            b.pool.add(name)
            if not (avalue.startswith("@") and not avalue.startswith("@android:")):
                b._typed(aname, avalue)
            if aname.startswith("android:"):
                rid = android_attrs.get(name)
                if rid is None:
                    raise KeyError("unknown android attribute: " + name)
                if (b.pool.get(name), rid) not in b.attr_names:
                    b.attr_names.append((b.pool.get(name), rid))
        for c in node.get("children", []):
            collect(c)

    collect(root)

    # string pool is now complete: emit resource map + tree
    resmap_len = len(b.pool)
    resmap = [0] * resmap_len
    for (sid, rid) in b.attr_names:
        if sid < resmap_len:
            resmap[sid] = rid

    stack = []
    body += b.namespace(RES_XML_START_NAMESPACE_TYPE)
    seen_ns = False

    def emit(node):
        nonlocal body, seen_ns
        if node.get("attrs") and not seen_ns:
            seen_ns = True
        body += walk(node)
        children = node.get("children", [])
        for c in children:
            emit(c)
        body += b.end_element(node["tag"])

    emit(root)
    body += b.namespace(RES_XML_END_NAMESPACE_TYPE)

    resmap_bytes = bytearray()
    resmap_bytes += struct.pack("<HHI", RES_XML_RESOURCE_MAP_TYPE, 8, 8 + 4 * resmap_len)
    for rid in resmap:
        resmap_bytes += struct.pack("<I", rid)

    pool_bytes = b.pool.build()
    head = struct.pack("<HHI", 0, 0, 0)
    total = 8 + len(pool_bytes) + len(resmap_bytes) + len(body)
    out = bytearray()
    out += struct.pack("<HHI", RES_XML_TYPE, 8, total)
    out += pool_bytes
    out += resmap_bytes
    out += body
    return bytes(out)


# --------------------------------------------------------------- ARSC ------
class ResourceTable:
    def __init__(self, package="app.sumi.store"):
        self.package = package
        self.entries = {}  # (type, name, config_key) -> value
        self.configs = {}

    def add(self, rtype, name, value, config=None):
        config = config or {}
        key = (rtype, name, config_key(config))
        self.entries[key] = (value, config)

    def reserve(self, rtype, name):
        self.add(rtype, name, ("ref", 0))

    def id_of(self, ref):
        """ref like mipmap/ic_launcher -> 0x7fTTEEEE"""
        rtype, name = ref.split("/", 1)
        types = sorted({k[0] for k in self.entries} | {rtype})
        if rtype not in types:
            raise KeyError("no such resource type: " + rtype)
        tid = types.index(rtype) + 1
        names = sorted({k[1] for k in self.entries if k[0] == rtype} | {name})
        eid = names.index(name)
        return 0x7F000000 | (tid << 16) | eid

    def build(self):
        types = sorted({k[0] for k in self.entries})
        global_pool = StringPool()
        # global value pool first (file paths / string values)
        values = {}
        for (rtype, name, ck), (value, config) in sorted(self.entries.items()):
            kind = value[0]
            if kind == "file":
                values[(rtype, name, ck)] = (TYPE_STRING, global_pool.add(value[1]))
            elif kind == "string":
                values[(rtype, name, ck)] = (TYPE_STRING, global_pool.add(value[1]))
            elif kind == "color":
                values[(rtype, name, ck)] = (TYPE_INT_COLOR_ARGB8, parse_color(value[1]))
            elif kind == "int":
                values[(rtype, name, ck)] = (TYPE_INT_DEC, int(value[1]))
            elif kind == "bool":
                values[(rtype, name, ck)] = (TYPE_INT_BOOLEAN, 0xFFFFFFFF if value[1] else 0)
            elif kind == "ref":
                values[(rtype, name, ck)] = (TYPE_REFERENCE, self.id_of(value[1]) if isinstance(value[1], str) else value[1])
            else:
                raise ValueError("bad value " + repr(value))

        type_pool = StringPool()
        for t in types:
            type_pool.add(t)
        key_pool = StringPool()
        entry_names = {}
        for t in types:
            names = sorted({k[1] for k in self.entries if k[0] == t})
            entry_names[t] = names
            for n in names:
                key_pool.add(n)

        type_pool_bytes = type_pool.build()
        key_pool_bytes = key_pool.build()
        global_pool_bytes = global_pool.build()

        # package body
        pkg_body = bytearray()
        # typeStrings / keyStrings offsets are relative to package chunk start
        header_size = 288
        type_strings_offset = header_size
        key_strings_offset = header_size + len(type_pool_bytes)
        pkg_body += type_pool_bytes
        pkg_body += key_pool_bytes

        type_chunks = {}
        for t in types:
            tid = types.index(t) + 1
            names = entry_names[t]
            # spec
            spec = bytearray()
            spec += struct.pack("<HHI", RES_TABLE_TYPE_SPEC_TYPE, 16, 16 + 4 * len(names))
            spec += struct.pack("<BBHI", tid, 0, 1, len(names))
            for _ in names:
                spec += struct.pack("<I", 0x00000001)  # default config present
            chunks = [bytes(spec)]
            # one type chunk per config
            cfgs = {}
            for (rtype, name, ck), (value, config) in self.entries.items():
                if rtype != t:
                    continue
                cfgs.setdefault(ck, {"config": config, "entries": {}})
                cfgs[ck]["entries"][names.index(name)] = values[(rtype, name, ck)]
            for ck, bucket in sorted(cfgs.items()):
                cfg_bytes = encode_config(bucket["config"])
                count = len(names)
                entries = bytearray()
                offsets = []
                for i in range(count):
                    if i in bucket["entries"]:
                        dt, data = bucket["entries"][i]
                        offsets.append(len(entries))
                        entries += struct.pack("<HHI", 8, 0, key_pool.get(names[i]))
                        entries += struct.pack("<HBBI", 8, 0, dt, data & 0xFFFFFFFF)
                    else:
                        offsets.append(NO_ENTRY)
                entries_start = 20 + len(cfg_bytes) + 4 * count
                body_len = entries_start + len(entries)
                chunk = bytearray()
                chunk += struct.pack("<HHI", RES_TABLE_TYPE_TYPE, 20 + len(cfg_bytes), body_len)
                chunk += struct.pack("<BBHI", tid, 0, 0, count)
                chunk += struct.pack("<I", entries_start)
                chunk += cfg_bytes
                for o in offsets:
                    chunk += struct.pack("<I", o)
                chunk += entries
                chunks.append(bytes(chunk))
            type_chunks[t] = chunks

        for t in types:
            for c in type_chunks[t]:
                pkg_body += c

        pkg_size = header_size + len(pkg_body)
        pkg = bytearray()
        pkg += struct.pack("<HHII", RES_TABLE_PACKAGE_TYPE, header_size, pkg_size, 0x7F)
        name_bytes = self.package.encode("utf-16-le")
        name_field = name_bytes + b"\x00" * (256 - len(name_bytes))
        pkg += name_field[:256]
        pkg += struct.pack("<IIII", type_strings_offset, 0, key_strings_offset, 0)
        pkg += b"\x00" * (header_size - 8 - 4 - 256 - 16)
        pkg += pkg_body

        total = 12 + len(global_pool_bytes) + len(pkg)
        out = bytearray()
        out += struct.pack("<HHII", RES_TABLE_TYPE, 12, total, 1)
        out += global_pool_bytes
        out += pkg
        return bytes(out)


def config_key(cfg):
    return tuple(sorted(cfg.items()))


def parse_color(s):
    s = s.lstrip("#")
    if len(s) == 6:
        s = "FF" + s
    return int(s, 16)


def encode_config(cfg):
    size = 64
    buf = bytearray(size)
    struct.pack_into("<I", buf, 0, size)
    lang = cfg.get("lang")
    if lang:
        buf[8:10] = lang[:2].encode("ascii")
    country = cfg.get("country")
    if country:
        buf[10:12] = country[:2].encode("ascii")
    if "density" in cfg:
        struct.pack_into("<H", buf, 14, cfg["density"] & 0xFFFF)
    if "sdk" in cfg:
        struct.pack_into("<H", buf, 24, cfg["sdk"])
    if "smallestWidth" in cfg:
        struct.pack_into("<H", buf, 30, cfg["smallestWidth"])
    return bytes(buf)
