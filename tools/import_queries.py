"""Extract only unambiguous read-only queries from GNOME's provider directory."""
import collections
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

source = "https://gitlab.gnome.org/GNOME/mobile-broadband-provider-info/-/blob/main/serviceproviders.xml"
queries = collections.defaultdict(set)
providers = collections.defaultdict(set)
xml = ET.parse(sys.argv[1])
for country in xml.getroot().findall("country"):
    for provider in country.findall("provider"):
        name = provider.findtext("name")
        for gsm in provider.findall("gsm"):
            for net in gsm.findall("network-id"):
                network = net.get("mcc") + net.get("mnc")
                if country.get("code") == "mx" and network == "33402" and name == "Telcel":
                    network = "334020"  # ITU E.212 assignment
                key = (country.get("code"), network)
                providers[key].add(name)
                for tag, label in [("balance-check", "Balance enquiry"), ("msisdn-query", "My phone number")]:
                    for code in gsm.findall(tag + "/ussd"):
                        if code.text and re.fullmatch(r"[*#][*#0-9]{1,24}#", code.text):
                            queries[key + (label,)].add(code.text)
rows = []
for (iso, network, label), codes in sorted(queries.items()):
    # Nigeria's regulator replaced operator-specific balance codes with *310#.
    if iso == "ng" and label == "Balance enquiry":
        continue
    names = providers[iso, network]
    if len(names) == 1 and len(codes) == 1:
        rows.append([label, next(iter(names))+" · Account", next(iter(codes)), iso, network, source, "query"])
dest = pathlib.Path(__file__).resolve().parents[1]/"app/src/main/assets/network-queries.tsv"
dest.write_text("".join("\t".join(row)+"\n" for row in rows), encoding="utf8")
identities = ["\t".join([country, network, " / ".join(sorted(names))]) for (country, network), names in sorted(providers.items())]
(dest.parent/"operators.tsv").write_text("\n".join(identities)+"\n",encoding="utf8")
