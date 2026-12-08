#!/usr/bin/env python3
import os
import re
import sys

BASE_DIR = "/data/user/0/ai.antigem/files/home/projects/HyperFactions"
OLD_PKG = "dev.hyperfactions"
NEW_PKG = "me.lotusfx.hyperfactions"

def rename_in_file(filepath):
    """Rename package and imports in a single Java file."""
    try:
        with open(filepath, 'r', encoding='utf-8') as f:
            content = f.read()
    except Exception as e:
        print(f"Error reading {filepath}: {e}")
        return False
    
    original = content
    changes = 0
    
    # 1. Replace package declarations
    # Match: package dev.hyperfactions.*; (but not if it's in a comment or string)
    # We'll do a simple regex replacement assuming it's on its own line
    pkg_pattern = r'^package\s+' + re.escape(OLD_PKG) + r'(\.\w+)*\s*;'
    new_pkg = 'package ' + NEW_PKG
    
    lines = content.split('\n')
    new_lines = []
    for line in lines:
        # Check if this line is a package declaration
        m = re.match(pkg_pattern, line)
        if m:
            # Replace the package name
            new_line = line.replace(OLD_PKG, NEW_PKG, 1)
            changes += 1
            new_lines.append(new_line)
        else:
            new_lines.append(line)
    
    content = '\n'.join(new_lines)
    
    # 2. Replace import statements
    # Match: import dev.hyperfactions.*; (various patterns)
    import_patterns = [
        (r'^import\s+' + re.escape(OLD_PKG) + r'(\.\w+)*\s*;', 
         r'import me.lotusfx.hyperfactions\1;'),
    ]
    
    # Simple replacement for import lines
    for line in content.split('\n'):
        if 'import ' in line and OLD_PKG in line:
            # Check if it's an import of hyperfactions
            new_line = line.replace(OLD_PKG, NEW_PKG)
            if new_line != line:
                changes += 1
                # Only replace if it's actually a hyperfactions import
                # (should end with ; or have the right pattern)
                content = content.replace(line, new_line, 1)
    
    # More robust: replace only lines that start with "import dev.hyperfactions"
    lines = content.split('\n')
    new_lines = []
    for line in lines:
        # Match import lines starting with "import dev.hyperfactions"
        if re.match(r'^import\s+dev\.hyperfactions', line):
            # Replace dev.hyperfactions with me.lotusfx.hyperfactions
            new_line = line.replace('dev.hyperfactions', 'me.lotusfx.hyperfactions')
            changes += 1
            new_lines.append(new_line)
        else:
            new_lines.append(line)
    
    content = '\n'.join(new_lines)
    
    # Final check: replace any remaining dev.hyperfactions that are import-related
    # But only if they look like imports (at the start of a line or after whitespace)
    lines = content.split('\n')
    new_lines = []
    for line in lines:
        # Replace dev.hyperfactions with me.lotusfx.hyperfactions only in import context
        # i.e., lines that contain "import dev.hyperfactions"
        if 'import dev.hyperfactions' in line:
            new_line = line.replace('dev.hyperfactions', 'me.lotusfx.hyperfactions')
            changes += 1 if new_line != line else 0
            new_lines.append(new_line)
        else:
            new_lines.append(line)
    
    content = '\n'.join(new_lines)
    
    # Verify no old package names remain (that should have been changed)
    # Count occurrences of old package that are NOT in comments/strings
    # Simple check: if the file still has "dev.hyperfactions" in package/import context, it's an issue
    # But we'll just check if package/import was changed
    
    if content != original:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(content)
        print(f"  Updated: {os.path.basename(filepath)} ({changes} changes)")
        return True
    else:
        print(f"  No changes needed: {os.path.basename(filepath)}")
        return False

def main():
    # Find all Java files
    java_files = []
    for root, dirs, files in os.walk(BASE_DIR):
        # Skip gradle, build, .git directories
        skip_dirs = {'.gradle', 'build', '.git', '.idea', '.m2', '.svn'}
        dirs[:] = [d for d in dirs if d not in skip_dirs]
        for f in files:
            if f.endswith('.java'):
                java_files.append(os.path.join(root, f))
    
    print(f"Found {len(java_files)} Java files to process")
    print(f"Renaming: {OLD_PKG} -> {NEW_PKG}")
    print()
    
    updated = 0
    total = 0
    for filepath in java_files:
        total += 1
        if rename_in_file(filepath):
            updated += 1
    
    print()
    print(f"Done: {updated}/{total} files updated")

if __name__ == "__main__":
    main()
