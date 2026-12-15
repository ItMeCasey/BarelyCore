#!/usr/bin/env python3
"""Publishes the release jars to our private Maven (https://itmecasey.com/maven/) as com.itmecasey:barelycore:<mc>-<loader>-<version>.

  python3 .github/scripts/publish_maven.py --jars jars --version 2026.12.4 [--dry-run]

Same layout and rules as Mod-Playbook/maven/publish_api.py: jar, pom, sha1 and md5 under com/itmecasey/barelycore/<version>/,
a version that is already on the server is skipped and never overwritten, only classes under com/itmecasey/barelycore/ and no
development tools. Uploads over ssh with the key in MAVEN_SSH_KEY_FILE to MAVEN_SSH_TARGET (user@host).
"""
import argparse
import glob
import hashlib
import io
import os
import re
import subprocess
import sys
import tarfile
import zipfile

REMOTE = '/var/www/maven'
GROUP = 'com.itmecasey'
ARTIFACT = 'barelycore'
PREFIX = 'com/itmecasey/barelycore/'
NAME = re.compile(r'^barelycore-(fabric|forge|neoforge)-mc(\d+\.\d+(?:\.\d+)?)-(\d{4}\.\d{1,2}\.\d+)\.jar$')


def ssh(command, data=None):
    cmd = ['ssh', '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=yes']
    if os.environ.get('MAVEN_SSH_KEY_FILE'):
        cmd += ['-i', os.environ['MAVEN_SSH_KEY_FILE'], '-o', 'IdentitiesOnly=yes']
    cmd += [os.environ['MAVEN_SSH_TARGET'], command]
    return subprocess.run(cmd, input=data, capture_output=True, timeout=600)


def check_jar(data):
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        classes = [n for n in z.namelist() if n.endswith('.class')]
    if not classes:
        sys.exit('The jar has no classes')
    if any('/dev/' in n for n in classes):
        sys.exit('The jar holds development tools')
    outside = [n for n in classes if not n.startswith(PREFIX)]
    if outside:
        sys.exit('The jar holds classes outside %s (first: %s)' % (PREFIX, outside[0]))
    return len(classes)


def pom(version):
    return ('<?xml version="1.0" encoding="UTF-8"?>\n<project xmlns="http://maven.apache.org/POM/4.0.0">\n'
            '  <modelVersion>4.0.0</modelVersion>\n  <groupId>%s</groupId>\n  <artifactId>%s</artifactId>\n'
            '  <version>%s</version>\n  <packaging>jar</packaging>\n  <name>%s</name>\n</project>\n'
            % (GROUP, ARTIFACT, version, ARTIFACT)).encode()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--jars', required=True, help='folder holding the release jars (searched two levels down)')
    ap.add_argument('--version', required=True)
    ap.add_argument('--dry-run', action='store_true')
    args = ap.parse_args()

    jars = sorted(glob.glob(os.path.join(args.jars, '*', '*.jar')) + glob.glob(os.path.join(args.jars, '*.jar')))
    if not jars:
        sys.exit('No jars in %s' % args.jars)
    failed = 0
    for path in jars:
        m = NAME.match(os.path.basename(path))
        if not m or m.group(3) != args.version:
            sys.exit('Unexpected jar name: %s' % os.path.basename(path))
        loader, mc, mod = m.groups()
        version = '%s-%s-%s' % (mc, loader, mod)
        name = '%s-%s' % (ARTIFACT, version)
        rel_dir = '%s/%s/%s' % (GROUP.replace('.', '/'), ARTIFACT, version)
        with open(path, 'rb') as f:
            jar = f.read()
        classes = check_jar(jar)
        print('%s:%s:%s (%d classes, %d KiB)' % (GROUP, ARTIFACT, version, classes, len(jar) // 1024))
        if args.dry_run:
            continue
        out = ssh('test -e %s/%s && echo yes || echo no' % (REMOTE, rel_dir))
        if out.returncode != 0:
            print('ssh failed: %s' % out.stderr.decode(errors='replace')[:300]); failed += 1; continue
        if out.stdout.decode().strip() == 'yes':
            print('  already on the server, left as it is'); continue
        p = pom(version)
        files = {name + '.jar': jar, name + '.jar.sha1': hashlib.sha1(jar).hexdigest().encode(),
                 name + '.jar.md5': hashlib.md5(jar).hexdigest().encode(), name + '.pom': p,
                 name + '.pom.sha1': hashlib.sha1(p).hexdigest().encode(), name + '.pom.md5': hashlib.md5(p).hexdigest().encode()}
        buf = io.BytesIO()
        with tarfile.open(fileobj=buf, mode='w') as tar:
            for fname, data in files.items():
                info = tarfile.TarInfo(rel_dir + '/' + fname)
                info.size = len(data); info.mode = 0o644
                tar.addfile(info, io.BytesIO(data))
        done = ssh('mkdir -p %s/%s && tar -C %s -k -xf - && chown -R www-data:www-data %s/com' % (REMOTE, rel_dir, REMOTE, REMOTE),
                   data=buf.getvalue())
        if done.returncode != 0:
            print('  upload failed: %s' % done.stderr.decode(errors='replace')[:300]); failed += 1
        else:
            print('  uploaded')
    if failed:
        sys.exit('%d jar(s) not published' % failed)


if __name__ == '__main__':
    main()
