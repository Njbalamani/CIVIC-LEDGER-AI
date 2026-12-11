"""Model registry and inference history.

All datasets referenced here are SYNTHETIC. They are generated deterministically
for development and evaluation only and are never official government data.
"""

from __future__ import annotations

import json
import os
import threading
import time
import uuid
from typing import Any, Dict, List, Optional


class ModelRegistry:
    def __init__(self, model_dir: Optional[str] = None) -> None:
        self.model_dir = model_dir or os.environ.get("AI_MODEL_DIR", "./.data")
        os.makedirs(self.model_dir, exist_ok=True)
        self._lock = threading.Lock()
        self._models: Dict[str, Dict[str, Any]] = {}
        self._history: List[Dict[str, Any]] = []
        self._history_path = os.path.join(self.model_dir, "inference_history.jsonl")
        self._models_path = os.path.join(self.model_dir, "models.json")
        self._load_history()

    def _load_history(self) -> None:
        if not os.path.exists(self._history_path):
            return
        try:
            with open(self._history_path, "r", encoding="utf-8") as fh:
                for line in fh:
                    line = line.strip()
                    if line:
                        self._history.append(json.loads(line))
            self._history = self._history[-1000:]
        except (OSError, json.JSONDecodeError):
            self._history = []

    def register(self, model: Dict[str, Any]) -> None:
        with self._lock:
            self._models[model["model_name"]] = model
            try:
                with open(self._models_path, "w", encoding="utf-8") as fh:
                    json.dump(list(self._models.values()), fh, indent=2)
            except OSError:
                pass

    def models(self) -> List[Dict[str, Any]]:
        with self._lock:
            return list(self._models.values())

    def model(self, name: str) -> Optional[Dict[str, Any]]:
        with self._lock:
            return self._models.get(name)

    def record_inference(self, endpoint: str, model_version: str, input_count: int,
                         output_count: int, latency_ms: float,
                         synthetic_data: bool = True) -> None:
        entry = {
            "id": str(uuid.uuid4()),
            "endpoint": endpoint,
            "model_version": model_version,
            "timestamp": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "input_count": int(input_count),
            "output_count": int(output_count),
            "latency_ms": round(float(latency_ms), 2),
            "synthetic_data": bool(synthetic_data),
        }
        with self._lock:
            self._history.append(entry)
            self._history = self._history[-1000:]
            try:
                with open(self._history_path, "a", encoding="utf-8") as fh:
                    fh.write(json.dumps(entry) + "\n")
            except OSError:
                pass

    def history(self, limit: int = 50) -> List[Dict[str, Any]]:
        with self._lock:
            return list(reversed(self._history[-max(1, min(limit, 500)):]))

    def evaluation_summary(self) -> Dict[str, Any]:
        with self._lock:
            summary = {}
            for name, model in self._models.items():
                summary[name] = {
                    "model_version": model.get("model_version"),
                    "status": model.get("status"),
                    "metrics": model.get("metrics", {}),
                    "dataset_reference": model.get("dataset_reference"),
                    "evaluation_note": "Metrics are computed on synthetic labelled test data and are indicative only.",
                }
            return {"models": summary, "synthetic_training_data": True}
