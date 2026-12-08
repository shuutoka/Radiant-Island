import gzip,struct,io
def read(data):
 s=io.BytesIO(gzip.decompress(data))
 def num(f):return struct.unpack('>'+f,s.read(struct.calcsize('>'+f)))[0]
 def string():return s.read(num('H')).decode('utf8','replace')
 def val(t):
  if t<=6:return num('xbhiqfd'[t])
  if t==8:return string()
  if t==9:
   k=num('B');return [val(k) for _ in range(num('i'))]
  if t==10:
   d={}
   while (k:=num('B')):
    name=string();d[name]=val(k)
   return d
  return [num({7:'b',11:'i',12:'q'}[t]) for _ in range(num('i'))]
 t=num('B');string();return val(t)
