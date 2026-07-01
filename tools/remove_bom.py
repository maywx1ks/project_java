import glob
import os

root = os.path.join('watchdog','src','main','java')
count=0
for path in glob.glob(os.path.join(root,'**','*.java'), recursive=True):
    with open(path,'rb') as f:
        b=f.read()
    if b.startswith(b'\xef\xbb\xbf'):
        with open(path,'wb') as f:
            f.write(b[3:])
        print('Fixed', path)
        count+=1
print('Done. Fixed', count, 'files.')
