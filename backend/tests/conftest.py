import os
import sys
from pathlib import Path

# Settings are read at import time. These placeholders never reach a real project: every test replaces the client.
os.environ["SUPABASE_URL"] = "https://example.supabase.co"
os.environ["SUPABASE_ANON_KEY"] = "eyJhbGciOiJIUzI1NiJ9.e30.test"
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
