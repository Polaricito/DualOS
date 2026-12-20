"""Samsung's internal camera IDs kept out of an AOSP guest's public camera list.

One UI's CameraManager.isPublicId calls an ID public when it is below 20 or from 100 up;
CameraManagerGlobal.getCameraIdList lists only those, so no app is offered the IDs 20-99
(the Galaxy A53 5G's 23, 52, 58 and 60: a second 0.6x entry and two more back lenses).
One UI's cameraserver refuses a third-party client that connects to one anyway ("client
org.lineageos.aperture can not use camera ID 58"). An AOSP framework has no such filter,
so Aperture (Evolution X, Galaxy A53 5G, 2026-12-19) showed the duplicated 0.6 / 1.0
zoom buttons and the ones that map to a hidden ID did nothing.

getCameraIdList(II) now returns only the public IDs, the same rule as One UI. Opening an ID
by name, the availability callbacks and getCameraIdListNoLazy are left as they are. Only a
guest whose camera app is not Samsung's takes it (ONEOS_HIDE_HIDDEN_CAMERA_IDS=1 in
patch-framework-camera.sh): Samsung Camera is permitted the hidden IDs.

Usage: guest_hidden_camera_ids.py <decoded framework dir>; prints the smali dir it changed,
nothing when the framework has no CameraManagerGlobal or is already patched.
"""
import glob
import os
import re
import sys

root = sys.argv[1]
hits = glob.glob(os.path.join(root, 'smali*/android/hardware/camera2/CameraManager$CameraManagerGlobal.smali'))
if not hits:
    sys.exit(0)
path = hits[0]
s = open(path).read()
if 'oneosPublicCameraIds' in s:
    sys.exit(0)  # already patched

HELPER = """
.method private static oneosPublicCameraIds([Ljava/lang/String;)[Ljava/lang/String;
    .locals 7

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    array-length v1, p0

    const/4 v2, 0x0

    :goto_loop
    if-ge v2, v1, :cond_done

    aget-object v3, p0, v2

    :try_start_0
    invoke-static {v3}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v4
    :try_end_0
    .catch Ljava/lang/NumberFormatException; {:try_start_0 .. :try_end_0} :catch_0

    const/16 v5, 0x14

    if-lt v4, v5, :cond_keep

    const/16 v5, 0x64

    if-lt v4, v5, :cond_skip

    goto :cond_keep

    :catch_0
    move-exception v6

    :cond_keep
    invoke-virtual {v0, v3}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z

    :cond_skip
    add-int/lit8 v2, v2, 0x1

    goto :goto_loop

    :cond_done
    invoke-virtual {v0}, Ljava/util/ArrayList;->size()I

    move-result v1

    new-array v1, v1, [Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/util/ArrayList;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Ljava/lang/String;

    return-object v0
.end method
"""

m = re.search(r'(\.method public [^\n]*getCameraIdList\(II\)\[Ljava/lang/String;\n)(.*?)(\.end method)', s, re.S)
if not m:
    sys.exit('CameraManagerGlobal.getCameraIdList(II): not found')
body = m.group(2)
# The AOSP form: the sorted array is returned as it is (One UI's filters it with isPublicId).
pat = re.compile(r'(invoke-static \{(p\d+)\}, Landroid/hardware/camera2/CameraManager\$CameraManagerGlobal;->sortCameraIds\(\[Ljava/lang/String;\)V\n(?:\s*\.line \d+\n)?\s*)return-object \2\n')
new, n = pat.subn(
    lambda x: x.group(1) + 'invoke-static {%s}, Landroid/hardware/camera2/CameraManager$CameraManagerGlobal;->oneosPublicCameraIds([Ljava/lang/String;)[Ljava/lang/String;\n\n    move-result-object %s\n\n    return-object %s\n' % (x.group(2), x.group(2), x.group(2)),
    body, count=1)
if n != 1:
    sys.exit('CameraManagerGlobal.getCameraIdList(II): the sorted list is not returned as it is (already filtered?)')
s = s[:m.start(2)] + new + s[m.end(2):]
# The helper goes before the method it serves.
s = s[:m.start(1)] + HELPER.lstrip('\n') + '\n' + s[m.start(1):]
open(path, 'w').write(s)
print(os.path.relpath(path, root).split('/')[0])
