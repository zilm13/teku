"""
Writes xmss_pruned_kat.json, a key and signature as the consensus-specs test helpers make them,
next to this file. XmssTest builds the same key and expects the same bytes.

Run it with the interpreter that `make pyspec` set up in the consensus-specs checkout, at the
commit docs/pqdc/pqdc-plan.md pins:

    <consensus-specs>/.venv/bin/python gen_xmss_pruned_kat.py
"""

import json
import subprocess
from pathlib import Path

from eth_consensus_specs.utils import xmss

SEED = bytes.fromhex("07" * 32)
LEAF_INDEX = 5
MESSAGE = bytes(range(32, 64))


def main():
    xmss.xmss_active = True
    commit = subprocess.check_output(
        ["git", "rev-parse", "HEAD"], cwd=Path(xmss.__file__).parent, text=True
    ).strip()
    kat = {
        "spec_commit": commit,
        "seed": SEED.hex(),
        # The spec's test keys are built over their first leaves only
        "first_leaf_index": 0,
        "last_leaf_index": xmss.TEST_KEY_LEAVES - 1,
        "leaf_index": LEAF_INDEX,
        "message": MESSAGE.hex(),
        "pubkey": bytes(xmss.SkToPk(SEED)).hex(),
        "signature": bytes(xmss.Sign(SEED, LEAF_INDEX, MESSAGE)).hex(),
    }
    with open(Path(__file__).with_name("xmss_pruned_kat.json"), "w") as file:
        json.dump(kat, file, indent=2)
        file.write("\n")


if __name__ == "__main__":
    main()
