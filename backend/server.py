from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json, sqlite3
from urllib.parse import urlparse
DB='issues.sqlite3'
with sqlite3.connect(DB) as c: c.execute('CREATE TABLE IF NOT EXISTS issues(id TEXT PRIMARY KEY, revision INTEGER, body TEXT)')
class Handler(BaseHTTPRequestHandler):
 def parse_request(self):
  import os, hmac
  if not super().parse_request():
   return False
  expected = os.environ.get("BUGTRACKER_API_KEY", "")
  supplied = self.headers.get("X-API-Key", "")
  if not expected or not hmac.compare_digest(expected, supplied):
   self.send_error(401)
   return False
  return True
 def reply(self,status,body=None):
  self.send_response(status); self.send_header('Content-Type','application/json'); self.end_headers()
  if body is not None: self.wfile.write(json.dumps(body).encode())
 def do_GET(self):
  if self.path!='/issues': return self.reply(404)
  with sqlite3.connect(DB) as c: rows=c.execute('SELECT body FROM issues').fetchall()
  self.reply(200,[json.loads(r[0]) for r in rows])
 def do_PUT(self):
  try:
   i=json.loads(self.rfile.read(int(self.headers['Content-Length'])))
   if self.path!='/issues/'+i['id'] or not isinstance(i['revision'],int): return self.reply(400)
   with sqlite3.connect(DB) as c: c.execute('INSERT INTO issues VALUES(?,?,?) ON CONFLICT(id) DO UPDATE SET revision=excluded.revision,body=excluded.body WHERE excluded.revision>=issues.revision',(i['id'],i['revision'],json.dumps(i)))
   self.reply(204)
  except (ValueError,KeyError,TypeError): self.reply(400)
if __name__=='__main__': ThreadingHTTPServer(('0.0.0.0',8080),Handler).serve_forever()
