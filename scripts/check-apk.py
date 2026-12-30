#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
import sys,zipfile
from pathlib import Path
source=Path(__file__).resolve().parents[1]/'app/src/main/resources/META-INF/xposed'
with zipfile.ZipFile(sys.argv[1]) as z:
    for name in ['java_init.list','module.prop','scope.list']:
        assert z.read(f'META-INF/xposed/{name}')==(source/name).read_bytes(), f'{name} differs from the source'
    assert 'assets/xposed_init' not in z.namelist(), 'Legacy entry point present'
    # DEX type references are expected; class definitions for Xposed must never be bundled.
    from dex_inventory import Dex
    all_defined=set()
    for name in z.namelist():
        if name.endswith('.dex'):
            dex=Dex(z.read(name))
            defined={dex.types[dex.u(dex.u(100)+32*i)] for i in range(dex.u(96))}
            assert not any(t.startswith(('Lio/github/libxposed/','Lde/robv/android/xposed/')) for t in defined), 'Xposed API must be compile-only'
            all_defined.update(defined)
    assert 'Lio/github/juanmacasado/musicvisualizer/hooks/EntryPoint;' in all_defined, 'EntryPoint missing from DEX'
print('PASS: libxposed entry point, properties and scope retained; Xposed framework classes not packaged')
