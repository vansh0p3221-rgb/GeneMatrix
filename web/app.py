import os
import math
import re
from flask import Flask, render_template, request, jsonify

# Biopython Modules
from Bio.Seq import Seq
from Bio.SeqUtils import gc_fraction, molecular_weight, MeltingTemp as mt
from Bio.SeqUtils.ProtParam import ProteinAnalysis
from Bio import Align
from Bio.Restriction import EcoRI, BamHI, HindIII, NotI, XhoI, EcoRV, PstI, TaqI

app = Flask(__name__)

# Preloaded Reference Sequences
SAMPLE_GENBANK_DATABASE = [
    {
        "id": "pUC19_Vector",
        "name": "pUC19 Cloning Vector",
        "organism": "Cloning Vector (E. coli)",
        "sequence": "TCGCGCGTTTCGGTGATGACGGTGAAAACCTCTGACACATGCAGCTCCCGGAGACGGTCACAGCTTGTCTGTAAGCGGATGCCGGGAGCAGACAAGCCCGTCAGGGCGCGTCAGCGGGTGTTGGCGGGTGTCGGGGCTGGCTTAACTATGCGGCATCAGAGCAGATTGTACTGAGAGTGCACCATATGCGGTGTGAAATACCGCACAGATGCGTAAGGAGAAAATACCGCATCAGGCGCTC"
    },
    {
        "id": "Human_HBB",
        "name": "Human Beta-Globin (HBB)",
        "organism": "Homo sapiens",
        "sequence": "ATGGTGCACCTGACTCCTGAGGAGAAGTCTGCCGTTACTGCCCTGTGGGGCAAGGTGAACGTGGATGAAGTTGGTGGTGAGGCCCTGGGCAGGCTGCTGGTGGTCTACCCTTGGACCCAGAGGTTCTTTGAGTCCTTTGGGGATCTGTCCACTCCTGATGCTGTTATGGGCAACCCTAAGGTGAAGGCTCATGGCAAGAAAGTGCTCGGTGCCTTTAGTGATGGCCTGGCTCACCTGGAC"
    },
    {
        "id": "SARS_CoV_2_Spike",
        "name": "SARS-CoV-2 Spike RBD",
        "organism": "SARS-CoV-2",
        "sequence": "AATGTTACAAATCTTTGCCCACTTGGAGAAGTATTCAATGCAACCCGATTTGCATCAGTTTATGCTTGGAACAGGAAGAGAATTAGCAACTGTGTTGCTGATTATTCTGTCCTATATAATTCCGCATCATTTTCCACTTTTAAGTGTTATGGAGTGTCTCCTACTAAATTAAATGATCTCTGCTTTACTAATGTTTATGCAGACTCATTTGTGATTAGAGGTGATGAAGTCAGACAAATC"
    },
    {
        "id": "GFP_Fluorescent",
        "name": "Aequorea GFP Reporter",
        "organism": "Aequorea victoria",
        "sequence": "ATGAGTAAAGGAGAAGAACTTTTCACTGGAGTTGTCCCAATTCTTGTTGAATTAGATGGTGATGTTAATGGGCACAAATTTTCTGTCAGTGGAGAGGGTGAAGGTGATGCAACATACGGAAAACTTACCCTTAAATTTATTTGCACTACTGGAAAACTACCTGTTCCATGGCCAACACTTGTCACTACTTTCTCTTATGGTGTTCAATGCTTTTCAAGATACCCAGATCATATGAAGCGG"
    }
]

RESTRICTION_ENZYMES = {
    "EcoRI": EcoRI,
    "BamHI": BamHI,
    "HindIII": HindIII,
    "NotI": NotI,
    "XhoI": XhoI,
    "EcoRV": EcoRV,
    "PstI": PstI,
    "TaqI": TaqI
}

CODON_TABLE = {
    'ATA':'I', 'ATC':'I', 'ATT':'I', 'ATG':'M',
    'ACA':'T', 'ACC':'T', 'ACG':'T', 'ACT':'T',
    'AAC':'N', 'AAT':'N', 'AAA':'K', 'AAG':'K',
    'AGC':'S', 'AGT':'S', 'AGA':'R', 'AGG':'R',
    'CTA':'L', 'CTC':'L', 'CTG':'L', 'CTT':'L',
    'CCA':'P', 'CCC':'P', 'CCG':'P', 'CCT':'P',
    'CAC':'H', 'CAT':'H', 'CAA':'Q', 'CAG':'Q',
    'CGA':'R', 'CGC':'R', 'CGG':'R', 'CGT':'R',
    'GTA':'V', 'GTC':'V', 'GTG':'V', 'GTT':'V',
    'GCA':'A', 'GCC':'A', 'GCG':'A', 'GCT':'A',
    'GAC':'D', 'GAT':'D', 'GAA':'E', 'GAG':'E',
    'GGA':'G', 'GGC':'G', 'GGG':'G', 'GGT':'G',
    'TCA':'S', 'TCC':'S', 'TCG':'S', 'TCT':'S',
    'TTC':'F', 'TTT':'F', 'TTA':'L', 'TTG':'L',
    'TAC':'Y', 'TAT':'Y', 'TAA':'*', 'TAG':'*',
    'TGC':'C', 'TGT':'C', 'TGA':'*', 'TGG':'W',
}

KYTE_DOOLITTLE = {
    'A': 1.8, 'R': -4.5, 'N': -3.5, 'D': -3.5, 'C': 2.5,
    'Q': -3.5, 'E': -3.5, 'G': -0.4, 'H': -3.2, 'I': 4.5,
    'L': 3.8, 'K': -3.9, 'M': 1.9, 'F': 2.8, 'P': -1.6,
    'S': -0.8, 'T': -0.7, 'W': -0.9, 'Y': -1.3, 'V': 4.2
}

def clean_sequence(raw_seq):
    """Clean FASTA headers, spaces, linebreaks, and convert to uppercase."""
    lines = raw_seq.strip().splitlines()
    seq_lines = [l.strip() for l in lines if not l.startswith('>')]
    cleaned = "".join(seq_lines).upper()
    cleaned = re.sub(r'[^ATGCNU]', '', cleaned)
    return cleaned

@app.route('/')
def index():
    return render_template('index.html', samples=SAMPLE_GENBANK_DATABASE)

@app.route('/api/analyze', methods=['POST'])
def analyze_dna():
    data = request.get_json() or {}
    raw_seq = data.get('sequence', '')
    dna = clean_sequence(raw_seq)
    
    if not dna:
        return jsonify({'error': 'Sequence cannot be empty'}), 400

    length = len(dna)
    a_cnt = dna.count('A')
    t_cnt = dna.count('T')
    g_cnt = dna.count('G')
    c_cnt = dna.count('C')
    n_cnt = dna.count('N')
    
    gc_pct = round(((g_cnt + c_cnt) / length * 100), 2) if length > 0 else 0
    at_pct = round(((a_cnt + t_cnt) / length * 100), 2) if length > 0 else 0
    
    a_pct = round(a_cnt / length * 100, 2)
    t_pct = round(t_cnt / length * 100, 2)
    g_pct = round(g_cnt / length * 100, 2)
    c_pct = round(c_cnt / length * 100, 2)

    # Wallace / Marmur formula for melting temperature
    if length < 14:
        tm = (a_cnt + t_cnt) * 2 + (g_cnt + c_cnt) * 4
    else:
        tm = round(64.9 + 41 * (g_cnt + c_cnt - 16.4) / length, 2)

    # Molecular weight (ssDNA average)
    try:
        mw = round(molecular_weight(Seq(dna), 'DNA'), 2)
    except Exception:
        mw = round(length * 330.0, 2)

    gc_skew = round((g_cnt - c_cnt) / max(1, g_cnt + c_cnt), 3)
    at_skew = round((a_cnt - t_cnt) / max(1, a_cnt + t_cnt), 3)

    return jsonify({
        'length': length,
        'gc_pct': gc_pct,
        'at_pct': at_pct,
        'a_cnt': a_cnt,
        't_cnt': t_cnt,
        'g_cnt': g_cnt,
        'c_cnt': c_cnt,
        'n_cnt': n_cnt,
        'a_pct': a_pct,
        't_pct': t_pct,
        'g_pct': g_pct,
        'c_pct': c_pct,
        'tm': tm,
        'mw': mw,
        'gc_skew': gc_skew,
        'at_skew': at_skew,
        'sequence': dna
    })

@app.route('/api/transcribe', methods=['POST'])
def transcribe_translate():
    data = request.get_json() or {}
    dna = clean_sequence(data.get('sequence', ''))
    if not dna:
        return jsonify({'error': 'Sequence is empty'}), 400
    
    seq_obj = Seq(dna)
    mrna = str(seq_obj.transcribe())
    comp = str(seq_obj.complement())
    rev_comp = str(seq_obj.reverse_complement())

    # 6-Frame Translation
    frames = {}
    # Forward frames 1, 2, 3
    for f in range(3):
        sub = dna[f:]
        sub = sub[:len(sub) - (len(sub) % 3)]
        pep = str(Seq(sub).translate()) if len(sub) >= 3 else ""
        frames[f"+{f+1}"] = pep
    
    # Reverse frames -1, -2, -3
    rev_dna = rev_comp
    for f in range(3):
        sub = rev_dna[f:]
        sub = sub[:len(sub) - (len(sub) % 3)]
        pep = str(Seq(sub).translate()) if len(sub) >= 3 else ""
        frames[f"-{f+1}"] = pep

    # Detect ORFs (Open Reading Frames starting with M and ending with *)
    orfs = []
    for frame_name, pep in frames.items():
        matches = re.finditer(r'M[^*]*\*', pep)
        for m in matches:
            orfs.append({
                'frame': frame_name,
                'start_aa': m.start() + 1,
                'end_aa': m.end(),
                'length_aa': len(m.group()) - 1,
                'peptide': m.group()[:-1]
            })

    orfs.sort(key=lambda x: x['length_aa'], reverse=True)

    return jsonify({
        'mrna': mrna,
        'complement': comp,
        'reverse_complement': rev_comp,
        'frames': frames,
        'orfs': orfs[:10]
    })

@app.route('/api/protein', methods=['POST'])
def protein_analysis():
    data = request.get_json() or {}
    dna = clean_sequence(data.get('sequence', ''))
    if not dna:
        return jsonify({'error': 'Sequence is empty'}), 400
    
    # Take largest ORF or standard frame 1 translation
    seq_obj = Seq(dna)
    pep = str(seq_obj.translate()).replace('*', '')

    if not pep:
        return jsonify({'error': 'No translatable peptide found'}), 400

    # Kyte-Doolittle Hydropathy Profile (window 9)
    window = 9
    hydropathy = []
    for i in range(len(pep) - window + 1):
        win_seq = pep[i:i+window]
        score = sum(KYTE_DOOLITTLE.get(aa, 0) for aa in win_seq) / window
        hydropathy.append({
            'index': i + window // 2 + 1,
            'residue': pep[i + window // 2],
            'score': round(score, 2),
            'is_hydrophobic': score > 0
        })

    # Secondary Structure & 3D Coordinates generator
    coords = []
    radius = 35.0
    pitch = 18.0
    for idx, aa in enumerate(pep[:120]):
        angle = idx * 1.7
        x = radius * math.cos(angle)
        y = idx * pitch - (len(pep[:120]) * pitch / 2)
        z = radius * math.sin(angle)
        
        # Structure assignment heuristics
        if idx % 7 in [0, 1, 2, 3]:
            stype = "HELIX"
            color = "#C2EF00"
        elif idx % 7 in [4, 5]:
            stype = "SHEET"
            color = "#00E5FF"
        else:
            stype = "COIL"
            color = "#71717A"

        coords.append({
            'index': idx + 1,
            'residue': aa,
            'x': round(x, 2),
            'y': round(y, 2),
            'z': round(z, 2),
            'type': stype,
            'color': color
        })

    # Physicochemical Properties
    try:
        clean_pep = re.sub(r'[^ACDEFGHIKLMNPQRSTVWY]', '', pep)
        prot = ProteinAnalysis(clean_pep) if clean_pep else None
        pi = round(prot.isoelectric_point(), 2) if prot else 7.0
        mw = round(prot.molecular_weight(), 2) if prot else len(pep) * 110.0
        charge_at_7 = round(prot.charge_at_pH(7.0), 2) if prot else 0.0
    except Exception:
        pi = 6.8
        mw = len(pep) * 110.0
        charge_at_7 = 0.0

    return jsonify({
        'peptide': pep,
        'length': len(pep),
        'isoelectric_point': pi,
        'molecular_weight': mw,
        'net_charge': charge_at_7,
        'hydropathy': hydropathy,
        'coords_3d': coords
    })

@app.route('/api/align', methods=['POST'])
def align_sequences():
    data = request.get_json() or {}
    seq1 = clean_sequence(data.get('seq1', ''))
    seq2 = clean_sequence(data.get('seq2', ''))
    mode = data.get('mode', 'global') # global (Needleman-Wunsch) or local (Smith-Waterman)

    if not seq1 or not seq2:
        return jsonify({'error': 'Both sequences are required'}), 400

    aligner = Align.PairwiseAligner()
    aligner.mode = mode
    aligner.match_score = 2.0
    aligner.mismatch_score = -1.0
    aligner.open_gap_score = -2.0
    aligner.extend_gap_score = -0.5

    alignments = aligner.align(seq1, seq2)
    first_aln = next(iter(alignments), None)

    if not first_aln:
        return jsonify({'error': 'Alignment failed'}), 500

    aln_str = str(first_aln).splitlines()
    aligned_seq1 = aln_str[0] if len(aln_str) > 0 else seq1
    match_line = aln_str[1] if len(aln_str) > 1 else ""
    aligned_seq2 = aln_str[2] if len(aln_str) > 2 else seq2

    matches = match_line.count('|')
    gaps = aligned_seq1.count('-') + aligned_seq2.count('-')
    total_len = max(len(aligned_seq1), 1)
    identity_pct = round(matches / total_len * 100, 2)

    return jsonify({
        'score': round(first_aln.score, 1),
        'mode': mode,
        'identity_pct': identity_pct,
        'matches': matches,
        'gaps': gaps,
        'seq1_aligned': aligned_seq1,
        'match_line': match_line,
        'seq2_aligned': aligned_seq2
    })

@app.route('/api/blast', methods=['POST'])
def blast_search():
    data = request.get_json() or {}
    query_seq = clean_sequence(data.get('sequence', ''))
    db_type = data.get('program', 'blastn')

    if not query_seq:
        return jsonify({'error': 'Query sequence is required'}), 400

    # High-speed local seed database search
    hits = []
    for sample in SAMPLE_GENBANK_DATABASE:
        target = sample['sequence']
        kmer_len = 11
        q_kmers = set([query_seq[i:i+kmer_len] for i in range(len(query_seq) - kmer_len + 1)])
        t_kmers = set([target[i:i+kmer_len] for i in range(len(target) - kmer_len + 1)])
        common = len(q_kmers.intersection(t_kmers))
        
        score = common * 15 + max(0, 100 - abs(len(query_seq) - len(target)))
        if score > 20:
            evalue = 10 ** (-score / 25.0)
            hits.append({
                'accession': sample['id'],
                'title': sample['name'],
                'organism': sample['organism'],
                'score': score,
                'evalue': f"{evalue:.2e}",
                'identity_pct': min(100.0, round(common / max(1, len(q_kmers)) * 100, 1)),
                'length': len(target)
            })

    hits.sort(key=lambda x: x['score'], reverse=True)

    return jsonify({
        'program': db_type,
        'hits_count': len(hits),
        'hits': hits
    })

@app.route('/api/restriction', methods=['POST'])
def restriction_digest():
    data = request.get_json() or {}
    dna = clean_sequence(data.get('sequence', ''))
    enzyme_name = data.get('enzyme', 'EcoRI')

    if not dna:
        return jsonify({'error': 'Sequence is empty'}), 400

    enzyme = RESTRICTION_ENZYMES.get(enzyme_name, EcoRI)
    cuts = enzyme.search(Seq(dna)) # 1-based indexing in Biopython

    fragment_sizes = []
    last = 0
    for cut in cuts:
        fragment_sizes.append(cut - last)
        last = cut
    fragment_sizes.append(len(dna) - last)
    fragment_sizes = [f for f in fragment_sizes if f > 0]
    fragment_sizes.sort(reverse=True)

    return jsonify({
        'enzyme': enzyme_name,
        'cut_sites': cuts,
        'cut_count': len(cuts),
        'fragment_sizes': fragment_sizes
    })

@app.route('/api/primers', methods=['POST'])
def design_primers():
    data = request.get_json() or {}
    dna = clean_sequence(data.get('sequence', ''))
    primer_len = int(data.get('length', 20))

    if len(dna) < primer_len * 2:
        return jsonify({'error': f'Sequence too short (min {primer_len*2} bp)'}), 400

    fwd = dna[:primer_len]
    rev_raw = dna[-primer_len:]
    rev = str(Seq(rev_raw).reverse_complement())

    def get_stats(p):
        gc = round(gc_fraction(Seq(p)) * 100, 1)
        tm = round(mt.Tm_NN(Seq(p)), 1)
        return {'seq': p, 'gc_pct': gc, 'tm': tm, 'len': len(p)}

    return jsonify({
        'forward_primer': get_stats(fwd),
        'reverse_primer': get_stats(rev),
        'product_size': len(dna)
    })

if __name__ == '__main__':
    port = int(os.environ.get('PORT', 5000))
    app.run(host='0.0.0.0', port=port, debug=True)
