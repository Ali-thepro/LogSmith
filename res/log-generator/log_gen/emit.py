"""Line builder: compose template + tokens + optional multiline trailer."""
import random
import re

from log_gen.tokens import build_token, _safe_format
from log_gen.stacktrace import build_stacktrace


PLACEHOLDER_RE = re.compile(r"\{([a-zA-Z_][a-zA-Z0-9_]*)\}")


class Emitter:
    def __init__(self, fmt_cfg):
        self.template = fmt_cfg["template"]
        self.tokens = {name: build_token(cfg) for name, cfg in (fmt_cfg.get("tokens") or {}).items()}
        self.messages = fmt_cfg.get("messages") or {}
        self.multiline = fmt_cfg.get("multiline")
        self.placeholder_order = PLACEHOLDER_RE.findall(self.template)

    def emit(self, phase, now):
        """Produces one log event. Returns a string (possibly multiline)."""
        ctx = {"now": now, "phase": phase, "messages": self.messages, "rendered": {}}
        # Render tokens in template-appearance order first, skipping message_ref so later tokens (level, svc, pid)
        # can be referenced inside the message body.
        deferred = []
        for name in self.placeholder_order:
            tok = self.tokens.get(name)
            if tok is None:
                continue
            if tok.__class__.__name__ == "MessageRefToken":
                deferred.append(name)
                continue
            if name in ctx["rendered"]:
                continue
            ctx["rendered"][name] = tok.render(ctx)
        for name in deferred:
            ctx["rendered"][name] = self.tokens[name].render(ctx)

        line = _safe_format(self.template, ctx["rendered"])

        if self.multiline and self._should_multiline(ctx["rendered"]):
            line = line + "\n" + self._build_multiline()
        return line

    def _should_multiline(self, rendered):
        when_level = self.multiline.get("when_level")
        if when_level and rendered.get("level") != when_level and rendered.get("log.level") != when_level:
            return False
        prob = float(self.multiline.get("probability", 0.3))
        return random.random() < prob

    def _build_multiline(self):
        emit_kind = self.multiline.get("emit", "stacktrace")
        if emit_kind != "stacktrace":
            return ""
        st = self.multiline.get("stacktrace") or {}
        exceptions = st.get("exceptions") or ["RuntimeException"]
        flavor = st.get("flavor", "java")
        # Support single-frame template format via a generic frames block
        mcfg = {"frames": st.get("frames", {"min": 8, "max": 25})}
        return build_stacktrace(mcfg, random.choice(exceptions), flavor)
