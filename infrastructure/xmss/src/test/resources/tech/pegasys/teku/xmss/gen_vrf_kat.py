"""
Writes vrf_kat.json, the VRF known answers that VrfTreeTest checks against, next to this file.

Run it with the interpreter that `make pyspec` set up in the consensus-specs checkout, at the
commit docs/pqdc/pqdc-plan.md pins:

    <consensus-specs>/.venv/bin/python gen_vrf_kat.py
"""

import json
import subprocess
from pathlib import Path

from eth_consensus_specs.eip8453 import minimal as spec
from eth_consensus_specs.test.helpers import keys

VALIDATOR_INDEX = 3
HELPER_SLOT = 9
SEED = bytes.fromhex("07" * 32)
# A slot near each end of the tree
DERIVED_SLOTS = [5, 2 ** int(spec.VRF_TREE_DEPTH) - 1]
# compute_vrf_node hashes 2**height leaves, so only the lowest siblings are affordable
DERIVED_HEIGHTS = 6


def to_hex(value):
    return "0x" + bytes(value).hex()


def derived(slot):
    seed = spec.Bytes32(SEED)
    return {
        "slot": slot,
        "secret": to_hex(spec.compute_vrf_secret(seed, spec.Uint64(slot))),
        "siblings": [
            to_hex(
                spec.compute_vrf_node(seed, spec.Uint64(height), spec.Uint64((slot >> height) ^ 1))
            )
            for height in range(DERIVED_HEIGHTS)
        ],
    }


def main():
    # The commit of the checkout that the spec was imported from
    commit = subprocess.check_output(
        ["git", "rev-parse", "HEAD"], cwd=Path(spec.__file__).parent, text=True
    ).strip()
    kat = {
        "spec_commit": commit,
        # The placeholder tree of the spec's test helpers, which passes is_valid_vrf_proof
        "helper_tree": {
            "root": to_hex(keys.get_vrf_root(VALIDATOR_INDEX)),
            "slot": HELPER_SLOT,
            "proof": [to_hex(part) for part in keys.get_vrf_proof(VALIDATOR_INDEX, HELPER_SLOT)],
        },
        # The secret of a slot and the lowest siblings of its leaf, as the spec derives them
        "derived": {
            "seed": to_hex(SEED),
            "slots": [derived(slot) for slot in DERIVED_SLOTS],
        },
    }
    with open(Path(__file__).with_name("vrf_kat.json"), "w") as file:
        json.dump(kat, file, indent=2)
        file.write("\n")


if __name__ == "__main__":
    main()
