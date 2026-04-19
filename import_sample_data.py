#!/usr/bin/env python3
"""
Firestore Sample Data Importer for Libritrack
This script helps import the sample data into Firestore.

Requirements:
    pip install firebase-admin

Usage:
    python3 import_sample_data.py

Make sure you have:
    1. Downloaded your Firebase service account key JSON file
    2. Set the path to the service account key below
"""

import json
import sys
from pathlib import Path

try:
    import firebase_admin
    from firebase_admin import credentials
    from firebase_admin import firestore
except ImportError:
    print("Error: firebase-admin not installed")
    print("Install it with: pip install firebase-admin")
    sys.exit(1)


def load_sample_data(filepath: str) -> dict:
    """Load sample data from JSON file"""
    with open(filepath, 'r') as f:
        return json.load(f)


def import_collection(db, collection_name: str, data: list) -> int:
    """Import a collection into Firestore"""
    count = 0
    for doc_data in data:
        doc_id = doc_data.get(f"{collection_name[:-1]}Id")  # Remove 's' for singular form

        if not doc_id:
            print(f"❌ Error: No ID found for {collection_name}")
            continue

        try:
            db.collection(collection_name).document(doc_id).set(doc_data)
            print(f"✓ Added {collection_name}/{doc_id}")
            count += 1
        except Exception as e:
            print(f"✗ Failed to add {collection_name}/{doc_id}: {e}")

    return count


def main():
    # Configuration
    SERVICE_ACCOUNT_KEY_PATH = "path/to/your/serviceAccountKey.json"  # Update this path
    SAMPLE_DATA_PATH = "firestore_sample_data.json"
    PROJECT_ID = "libritrack-55c60"

    # Check if sample data file exists
    if not Path(SAMPLE_DATA_PATH).exists():
        print(f"❌ Error: {SAMPLE_DATA_PATH} not found!")
        sys.exit(1)

    # Check if service account key exists
    if not Path(SERVICE_ACCOUNT_KEY_PATH).exists():
        print(f"\n❌ Error: Service account key not found at {SERVICE_ACCOUNT_KEY_PATH}")
        print("\nTo get your service account key:")
        print("1. Go to Firebase Console: https://console.firebase.google.com/")
        print("2. Select your project 'libritrack-55c60'")
        print("3. Go to Project Settings → Service Accounts")
        print("4. Click 'Generate New Private Key'")
        print("5. Update the SERVICE_ACCOUNT_KEY_PATH variable in this script")
        sys.exit(1)

    # Initialize Firebase
    try:
        if not firebase_admin._apps:
            cred = credentials.Certificate(SERVICE_ACCOUNT_KEY_PATH)
            firebase_admin.initialize_app(cred, {
                'projectId': PROJECT_ID,
            })

        db = firestore.client()
    except Exception as e:
        print(f"❌ Error initializing Firebase: {e}")
        sys.exit(1)

    # Load sample data
    print(f"📂 Loading sample data from {SAMPLE_DATA_PATH}...")
    try:
        data = load_sample_data(SAMPLE_DATA_PATH)
    except json.JSONDecodeError as e:
        print(f"❌ Error: Invalid JSON in {SAMPLE_DATA_PATH}: {e}")
        sys.exit(1)

    print("✓ Sample data loaded successfully\n")

    # Import collections
    print("📥 Starting import to Firestore...\n")
    total_docs = 0

    collections_order = ['users', 'libraries', 'desks', 'reservations']

    for collection_name in collections_order:
        if collection_name in data:
            print(f"📦 Importing {collection_name}...")
            count = import_collection(db, collection_name, data[collection_name])
            total_docs += count
            print(f"   {count}/{len(data[collection_name])} documents imported\n")

    print("=" * 50)
    print(f"✅ Import completed! {total_docs} documents added to Firestore")
    print("=" * 50)


if __name__ == "__main__":
    main()

