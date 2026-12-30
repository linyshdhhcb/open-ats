"""Validate the contents of an offline Docker save archive without consulting Docker or a local image cache."""
import argparse
import gzip
import hashlib
import json
from pathlib import Path
import tarfile


def digest(stream):
    return hashlib.file_digest(stream,"sha256").hexdigest()


def check(folder, trusted):
    raw=(folder/"manifest.json").read_bytes()
    if hashlib.sha256(raw).hexdigest()!=trusted:
        raise ValueError("Manifest digest mismatch")
    release=json.loads(raw)
    expected={entry["name"]:entry["id"] for entry in release["images"].values()}
    path=folder/"runtime.tar"
    with path.open("rb") as f:
        if digest(f)!=release["files"]["runtime.tar"]["sha256"]:
            raise ValueError("Archive digest mismatch")
    count=0
    with tarfile.open(path,"r") as archive:
        names=archive.getnames()
        if len(set(names))!=len(names):
            raise ValueError("Duplicate tar entry")
        images=json.load(archive.extractfile("manifest.json"))
        actual={}
        for row in images:
            with archive.extractfile(row["Config"]) as config:
                identity=config.read()
            name,=row["RepoTags"]
            actual[name]="sha256:"+hashlib.sha256(identity).hexdigest()
            obj=json.loads(identity)
            if obj["os"]!="linux" or obj["architecture"]!="amd64":
                raise ValueError("Unsupported target architecture")
            for layer,want in zip(row["Layers"],obj["rootfs"]["diff_ids"],strict=True):
                if not archive.getmember(layer).isfile():
                    raise ValueError("Missing layer")
                with archive.extractfile(layer) as src:
                    content=gzip.GzipFile(fileobj=src) if src.peek(2)[:2]==b"\x1f\x8b" else src
                    if "sha256:"+digest(content)!=want:
                        raise ValueError("Invalid layer digest")
                count+=1
        if len(images)!=len(expected) or actual!=expected:
            raise ValueError("Image list mismatch")
    return len(images),count


if __name__=="__main__":
    cli=argparse.ArgumentParser(description=__doc__)
    cli.add_argument("path",type=Path)
    cli.add_argument("--sha256",required=True)
    args=cli.parse_args()
    images,layers=check(args.path,args.sha256)
    print(f"Verified {images} image configurations and {layers} filesystem layers entirely from offline media.")
