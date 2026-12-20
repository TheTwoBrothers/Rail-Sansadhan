import subprocess
import sys


backend = subprocess.Popen([
    sys.executable,
    "-m",
    "uvicorn",
    "backend.app.main:app",
    "--reload"
])

frontend = subprocess.Popen([
    sys.executable,
    "-m",
    "streamlit",
    "run",
    "frontend/app.py"
])

print("FastAPI: http://127.0.0.1:8000")
print("Streamlit: http://localhost:8501")

try:
    backend.wait()
    frontend.wait()

except KeyboardInterrupt:
    print("\nStopping servers...")

finally:
    backend.terminate()
    frontend.terminate()

    backend.wait()
    frontend.wait()