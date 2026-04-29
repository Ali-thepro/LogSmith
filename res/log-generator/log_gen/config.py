"""YAML loader + schema validator for format files."""
import os

import yaml


FORMATS_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "formats")


REQUIRED_TOKEN_TYPES = {
    "timestamp", "weighted", "choice", "int", "fixed", "uuid",
    "ip", "http_method", "http_status", "message_ref", "faker",
}


def formats_dir():
    return FORMATS_DIR


def list_formats():
    out = []
    for name in sorted(os.listdir(FORMATS_DIR)):
        if name.endswith(".yaml") or name.endswith(".yml"):
            out.append(os.path.splitext(name)[0])
    return out


def load_format(name):
    path = os.path.join(FORMATS_DIR, f"{name}.yaml")
    if not os.path.exists(path):
        path_yml = os.path.join(FORMATS_DIR, f"{name}.yml")
        if os.path.exists(path_yml):
            path = path_yml
        else:
            raise FileNotFoundError(f"format file not found: {name}")
    with open(path) as f:
        data = yaml.safe_load(f)
    validate_format(data, name)
    return data


def validate_format(data, name):
    errors = []
    if not isinstance(data, dict):
        raise ValueError(f"{name}: root must be a mapping")
    if "name" not in data:
        errors.append("missing 'name'")
    if "template" not in data:
        errors.append("missing 'template'")
    if "tokens" not in data or not isinstance(data["tokens"], dict):
        errors.append("missing or invalid 'tokens'")
    else:
        for tname, tcfg in data["tokens"].items():
            if not isinstance(tcfg, dict) or "type" not in tcfg:
                errors.append(f"token {tname!r}: missing 'type'")
                continue
            if tcfg["type"] not in REQUIRED_TOKEN_TYPES:
                errors.append(f"token {tname!r}: unknown type {tcfg['type']!r}")
    if "messages" in data and not isinstance(data["messages"], dict):
        errors.append("'messages' must be a mapping of phase -> list")
    if errors:
        raise ValueError(f"format {name!r} invalid: " + "; ".join(errors))
