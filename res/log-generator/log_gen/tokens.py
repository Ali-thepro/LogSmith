"""Token types — render into template substitution strings."""
import random
import re
import uuid
from datetime import datetime, timezone


# Supports dotted names (e.g. `{log.level}` for ECS JSON) and underscored names.
PLACEHOLDER_RE = re.compile(r"\{([a-zA-Z_][a-zA-Z0-9_.]*)\}")


FAKER_POOLS = {
    "user_agent": [
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 13_4) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.5 Safari/605.1.15",
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.0.0 Safari/537.36",
        "curl/8.1.2",
        "Wget/1.21.4",
        "python-requests/2.31.0",
        "PostmanRuntime/7.34.0",
        "Go-http-client/1.1",
    ],
    "email": [
        "alice@example.com", "bob@example.com", "carol@example.net",
        "david@logsmith.io", "eve@acme.test", "frank@dev.local",
    ],
    "path": [
        "/api/users", "/api/orders", "/api/orders/42", "/health", "/metrics",
        "/login", "/logout", "/api/v1/items", "/api/v1/items/12/reviews",
        "/static/app.css", "/favicon.ico", "/robots.txt", "/", "/admin",
    ],
    "user_id": [f"u{i:05d}" for i in range(1, 201)],
    "url": [
        "https://api.example.com/v1/data", "https://cdn.example.net/assets/img.png",
        "https://auth.logsmith.io/oauth/token", "https://example.org/docs",
    ],
}


HTTP_METHOD_DEFAULTS = {"GET": 70, "POST": 15, "PUT": 5, "DELETE": 3, "PATCH": 2, "HEAD": 3, "OPTIONS": 2}
HTTP_STATUS_DEFAULTS = {"200": 70, "201": 5, "204": 3, "301": 2, "400": 3, "401": 2, "403": 2, "404": 5, "500": 3, "502": 1, "503": 2, "504": 2}


def _weighted_pick(mapping):
    keys = list(mapping.keys())
    weights = [mapping[k] for k in keys]
    return random.choices(keys, weights=weights, k=1)[0]


def _format_ts(dt, fmt):
    if fmt == "iso8601":
        # milliseconds, Z suffix
        ms = dt.microsecond // 1000
        return dt.strftime("%Y-%m-%dT%H:%M:%S") + f".{ms:03d}Z"
    if fmt == "rfc3339":
        return dt.strftime("%Y-%m-%dT%H:%M:%S%z") or dt.strftime("%Y-%m-%dT%H:%M:%SZ")
    if fmt == "rfc3339nano":
        # 9-digit nanosecond precision, Z suffix. datetime exposes microseconds only,
        # so we pad the trailing three digits with zeros — good enough for demo.
        return dt.strftime("%Y-%m-%dT%H:%M:%S.") + f"{dt.microsecond:06d}000Z"
    if fmt == "rfc3164":
        return dt.strftime("%b %d %H:%M:%S").replace("  ", " ")
    if fmt == "asctime":
        # Python logging.Formatter default + Log4j2 %d{DEFAULT}: comma-separated milliseconds.
        ms = dt.microsecond // 1000
        return dt.strftime("%Y-%m-%d %H:%M:%S") + f",{ms:03d}"
    if fmt == "glog":
        # Google glog default prefix format: MMdd HH:MM:SS.uuuuuu (no year).
        return dt.strftime("%m%d %H:%M:%S.") + f"{dt.microsecond:06d}"
    if fmt == "epoch_ms":
        return str(int(dt.timestamp() * 1000))
    if fmt.startswith("strftime:"):
        return dt.strftime(fmt[len("strftime:"):])
    raise ValueError(f"unsupported timestamp format: {fmt}")


class Token:
    def render(self, ctx):
        raise NotImplementedError


class TimestampToken(Token):
    def __init__(self, cfg):
        self.fmt = cfg.get("format", "iso8601")

    def render(self, ctx):
        return _format_ts(ctx["now"], self.fmt)


class WeightedToken(Token):
    def __init__(self, cfg):
        self.values = {str(k): float(v) for k, v in cfg["values"].items()}

    def render(self, ctx):
        return _weighted_pick(self.values)


class ChoiceToken(Token):
    def __init__(self, cfg):
        v = cfg["values"]
        if isinstance(v, dict):
            self.mode = "weighted"
            self.values = {str(k): float(w) for k, w in v.items()}
        else:
            self.mode = "uniform"
            self.values = [str(x) for x in v]

    def render(self, ctx):
        if self.mode == "weighted":
            return _weighted_pick(self.values)
        return random.choice(self.values)


class IntToken(Token):
    def __init__(self, cfg):
        self.lo = int(cfg["min"])
        self.hi = int(cfg["max"])
        self.stable = bool(cfg.get("stable_per_run", False))
        self._frozen = None
        if self.stable:
            self._frozen = random.randint(self.lo, self.hi)

    def render(self, ctx):
        if self.stable:
            return str(self._frozen)
        return str(random.randint(self.lo, self.hi))


class FixedToken(Token):
    def __init__(self, cfg):
        self.value = str(cfg["value"])

    def render(self, ctx):
        return self.value


class UuidToken(Token):
    def render(self, ctx):
        return str(uuid.uuid4())


class IpToken(Token):
    def __init__(self, cfg):
        self.version = int(cfg.get("version", 4))
        self.private = bool(cfg.get("private", False))

    def render(self, ctx):
        if self.version == 6:
            if self.private:
                parts = ["fd00"] + [f"{random.randint(0, 0xffff):x}" for _ in range(7)]
            else:
                parts = [f"{random.randint(0, 0xffff):x}" for _ in range(8)]
            return ":".join(parts)
        if self.private:
            blocks = [
                (10, 0, 0, 0, 8),
                (172, 16, 0, 0, 12),
                (192, 168, 0, 0, 16),
            ]
            b = random.choice(blocks)
            if b[0] == 10:
                return f"10.{random.randint(0,255)}.{random.randint(0,255)}.{random.randint(1,254)}"
            if b[0] == 172:
                return f"172.{random.randint(16,31)}.{random.randint(0,255)}.{random.randint(1,254)}"
            return f"192.168.{random.randint(0,255)}.{random.randint(1,254)}"
        return f"{random.randint(1,223)}.{random.randint(0,255)}.{random.randint(0,255)}.{random.randint(1,254)}"


class HttpMethodToken(Token):
    def __init__(self, cfg):
        v = (cfg or {}).get("values")
        if v:
            self.weights = {str(k): float(w) for k, w in v.items()}
        else:
            self.weights = {k: float(v) for k, v in HTTP_METHOD_DEFAULTS.items()}

    def render(self, ctx):
        return _weighted_pick(self.weights)


class HttpStatusToken(Token):
    def __init__(self, cfg):
        v = (cfg or {}).get("values")
        if v:
            self.weights = {str(k): float(w) for k, w in v.items()}
        else:
            self.weights = dict(HTTP_STATUS_DEFAULTS)

    def render(self, ctx):
        return _weighted_pick(self.weights)


class MessageRefToken(Token):
    """Picks a message from the current lifecycle phase's bank, then template-substitutes it."""
    def render(self, ctx):
        phase = ctx["phase"]
        bank = ctx["messages"].get(phase) or ctx["messages"].get("steady") or ["<no-message>"]
        raw = random.choice(bank)
        return _safe_format(raw, ctx["rendered"])


class FakerToken(Token):
    def __init__(self, cfg):
        self.kind = cfg["kind"]
        if self.kind not in FAKER_POOLS:
            raise ValueError(f"unsupported faker kind: {self.kind}")

    def render(self, ctx):
        return random.choice(FAKER_POOLS[self.kind])


def render_template(template, values):
    """Regex-based placeholder substitution.

    Unlike str.format, this does NOT treat `{` / `}` specially, so templates
    for JSON output don't need doubled braces. Unknown placeholders are left
    in place so `{msg}` can be filled on a later pass (e.g. message_ref).
    """
    def _sub(m):
        key = m.group(1)
        if key in values:
            return str(values[key])
        return m.group(0)
    return PLACEHOLDER_RE.sub(_sub, template)


# Back-compat alias.
_safe_format = render_template


TOKEN_CLASSES = {
    "timestamp": TimestampToken,
    "weighted": WeightedToken,
    "choice": ChoiceToken,
    "int": IntToken,
    "fixed": FixedToken,
    "uuid": UuidToken,
    "ip": IpToken,
    "http_method": HttpMethodToken,
    "http_status": HttpStatusToken,
    "message_ref": MessageRefToken,
    "faker": FakerToken,
}


def build_token(cfg):
    ttype = cfg.get("type")
    if ttype not in TOKEN_CLASSES:
        raise ValueError(f"unknown token type: {ttype}")
    cls = TOKEN_CLASSES[ttype]
    # UuidToken / MessageRefToken take no cfg
    if ttype in ("uuid", "message_ref"):
        return cls()
    return cls(cfg)
