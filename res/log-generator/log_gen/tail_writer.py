"""Append + rotate log writer for live mode."""
import os
import re


class TailWriter:
    def __init__(self, path, overwrite=False, split_by=None):
        self.path = path
        self.split_by = split_by  # dict: {"unit": "lines"|"bytes", "value": N} or None
        self._lines_in_current = 0
        self._bytes_in_current = 0
        os.makedirs(os.path.dirname(os.path.abspath(path)) or ".", exist_ok=True)
        mode = "w" if overwrite else "a"
        self._fh = open(path, mode, buffering=1)
        if not overwrite and os.path.exists(path):
            try:
                self._bytes_in_current = os.path.getsize(path)
            except OSError:
                self._bytes_in_current = 0

    def write_line(self, line):
        if not line.endswith("\n"):
            line = line + "\n"
        self._fh.write(line)
        self._fh.flush()
        try:
            os.fsync(self._fh.fileno())
        except OSError:
            pass
        self._lines_in_current += line.count("\n")
        self._bytes_in_current += len(line.encode("utf-8", "ignore"))
        if self._should_rotate():
            self._rotate()

    def _should_rotate(self):
        if not self.split_by:
            return False
        unit = self.split_by["unit"]
        val = int(self.split_by["value"])
        if unit == "lines":
            return self._lines_in_current >= val
        if unit == "bytes":
            return self._bytes_in_current >= val
        return False

    def _rotate(self):
        self._fh.close()
        # app.log -> app.log.1, shifting any existing .1, .2, etc. up
        idx = 1
        while os.path.exists(f"{self.path}.{idx}"):
            idx += 1
        for i in range(idx - 1, 0, -1):
            os.rename(f"{self.path}.{i}", f"{self.path}.{i + 1}")
        os.rename(self.path, f"{self.path}.1")
        self._fh = open(self.path, "w", buffering=1)
        self._lines_in_current = 0
        self._bytes_in_current = 0

    def close(self):
        try:
            self._fh.close()
        except Exception:
            pass


_SPLIT_RE = re.compile(r"^(\d+)\s*(lines|bytes)$")


def parse_split_by(s):
    """Parse '1000lines' or '5000000bytes' into {'unit': ..., 'value': ...}."""
    if not s:
        return None
    m = _SPLIT_RE.match(s.strip())
    if not m:
        raise ValueError(f"invalid --split-by value: {s}")
    return {"value": int(m.group(1)), "unit": m.group(2)}
