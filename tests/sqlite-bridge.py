import sqlite3,json,sys
c=sqlite3.connect(':memory:');c.row_factory=sqlite3.Row
for p in ['drizzle/0000_cafe.sql','drizzle/0001_menu_and_admin.sql']:c.executescript(open(p).read())
for line in sys.stdin:
 try:
  b=json.loads(line);rows=c.execute(b['sql'],b.get('args',[]));result=[dict(r) for r in rows.fetchall()];c.commit();print(json.dumps({'id':b['id'],'result':result}),flush=True)
 except Exception as e:print(json.dumps({'id':b.get('id'),'error':str(e)}),flush=True)
