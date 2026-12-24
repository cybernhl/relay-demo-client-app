import pathlib, subprocess, sys
root = pathlib.Path(__file__).resolve().parents[1]

def test_dry_run_prints_request():
    out = subprocess.run([sys.executable, "-m", "app.main", "--dry-run",
                          "--url", "https://api.example.com/v1/ping"],
                         cwd=root, capture_output=True, text=True)
    assert out.returncode == 0, out.stderr
    assert "[println] GET https://api.example.com/v1/ping" in out.stdout
    assert "simulated" in out.stdout

def test_no_transport_terms_in_public_surface():
    for p in list((root/"app").glob("*.py")) + [root/"README.md"]:
        text = p.read_text().lower()
        for term in ("mqtt", "broker", "topic"):
            assert term not in text, f"{term} leaked in {p}"

if __name__ == "__main__":
    test_dry_run_prints_request(); test_no_transport_terms_in_public_surface(); print("ok")
