"""Language-specific stack-trace frame builders."""
import random


JAVA_PKGS = [
    "com.logsmith.order", "com.logsmith.payment", "org.springframework.web",
    "org.springframework.boot", "org.hibernate.engine", "java.util.concurrent",
    "com.fasterxml.jackson.databind", "io.netty.channel",
]
JAVA_CLASSES = ["OrderService", "PaymentController", "UserRepository", "KafkaListener", "AuthFilter", "JdbcExecutor"]
JAVA_METHODS = ["process", "handle", "execute", "findById", "save", "doFilter", "invoke"]

PY_FILES = [
    "/app/main.py", "/app/views.py", "/app/models/user.py", "/app/services/order.py",
    "/usr/lib/python3.11/site-packages/django/core/handlers/base.py",
    "/usr/lib/python3.11/site-packages/flask/app.py",
]
PY_FUNCS = ["dispatch_request", "handle_request", "process_view", "save", "get_queryset", "wsgi_app"]
PY_CODE = [
    "return self._process(request)",
    "user = User.objects.get(pk=pk)",
    "raise ValueError('bad input')",
    "response = view(request, *args, **kwargs)",
    "result.append(item.serialize())",
]

RUBY_FILES = [
    "/app/controllers/orders_controller.rb", "/app/models/order.rb",
    "/gems/actionpack-7.0.4/lib/action_controller/base.rb",
    "/gems/activerecord-7.0.4/lib/active_record/core.rb",
]
RUBY_METHODS = ["call", "process_action", "dispatch", "find", "save!", "perform"]

GO_FILES = [
    "/go/src/app/main.go", "/go/src/app/handlers/order.go",
    "/usr/local/go/src/net/http/server.go", "/go/pkg/mod/github.com/gin-gonic/gin@v1.9.1/context.go",
]

NODE_FILES = [
    "/app/server.js", "/app/routes/orders.js", "/node_modules/express/lib/router/index.js",
    "/node_modules/express/lib/application.js", "internal/process/task_queues.js",
]
NODE_FUNCS = ["handleRequest", "processTicksAndRejections", "Layer.handle", "Function.next", "Route.dispatch"]

CPP_FUNCS = ["OrderService::process", "std::__cxx11::basic_string::assign", "Server::handleRequest", "main"]


def _java_frame(_cfg):
    pkg = random.choice(JAVA_PKGS)
    cls = random.choice(JAVA_CLASSES)
    method = random.choice(JAVA_METHODS)
    line = random.randint(20, 850)
    return f"\tat {pkg}.{cls}.{method}({cls}.java:{line})"


def _python_frame(_cfg):
    f = random.choice(PY_FILES)
    func = random.choice(PY_FUNCS)
    line = random.randint(10, 600)
    code = random.choice(PY_CODE)
    return f'  File "{f}", line {line}, in {func}\n    {code}'


def _ruby_frame(_cfg):
    f = random.choice(RUBY_FILES)
    line = random.randint(10, 400)
    method = random.choice(RUBY_METHODS)
    return f"\tfrom {f}:{line}:in `{method}'"


def _go_frame(_cfg):
    f = random.choice(GO_FILES)
    line = random.randint(10, 900)
    off = random.randint(0x10, 0xff)
    return f"\t{f}:{line} +0x{off:x}"


def _node_frame(_cfg):
    f = random.choice(NODE_FILES)
    func = random.choice(NODE_FUNCS)
    line = random.randint(10, 500)
    col = random.randint(1, 80)
    return f"    at {func} ({f}:{line}:{col})"


def _cpp_frame(_cfg):
    func = random.choice(CPP_FUNCS)
    addr = random.randint(0x400000, 0x7fffffff)
    return f"    @ 0x{addr:016x}  {func}"


FRAME_BUILDERS = {
    "java": _java_frame,
    "python": _python_frame,
    "ruby": _ruby_frame,
    "go": _go_frame,
    "node": _node_frame,
    "cpp": _cpp_frame,
}


def build_stacktrace(mcfg, exception_name, flavor):
    """Return a multiline string: header + N frames."""
    frames_cfg = mcfg.get("frames", {"min": 8, "max": 25})
    n = random.randint(int(frames_cfg["min"]), int(frames_cfg["max"]))
    builder = FRAME_BUILDERS.get(flavor, _java_frame)
    if flavor == "java":
        header = f"{exception_name}: {random.choice(['null reference', 'illegal state', 'I/O failed', 'timeout expired'])}"
    elif flavor == "python":
        header = f"Traceback (most recent call last):"
    elif flavor == "ruby":
        header = f"{exception_name} ({random.choice(['undefined method', 'nil reference', 'connection refused'])})"
    elif flavor == "go":
        header = f"goroutine 1 [running]:\n{exception_name}"
    elif flavor == "node":
        header = f"{exception_name}: {random.choice(['cannot read property', 'is not a function', 'ECONNREFUSED'])}"
    elif flavor == "cpp":
        header = f"*** SIGSEGV ({exception_name}) received by PID {random.randint(100, 9999)} ***"
    else:
        header = exception_name
    frames = [builder(None) for _ in range(n)]
    return header + "\n" + "\n".join(frames)
