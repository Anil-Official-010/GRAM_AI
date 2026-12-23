import inspect
import os

import numpy as np
import pandas as pd
import torch
from torch.utils.data import Dataset
from transformers import (
    DistilBertForSequenceClassification,
    DistilBertTokenizerFast,
    Trainer,
    TrainingArguments,
)

os.environ["WANDB_DISABLED"] = "true"

MODEL_NAME = "distilbert-base-uncased"
MAX_LENGTH = 128
OUTPUT_DIR = "./gramai_fraud_model"
TRAIN_CSV = "final_train_dataset.csv"
TEST_CSV = "final_test_dataset.csv"

print("Gram Rakshak AI - Training Script Started")

# Load Datasets
try:
    train_df = pd.read_csv(TRAIN_CSV)
    test_df = pd.read_csv(TEST_CSV)
except Exception as e:
    raise SystemExit(f"Could not load datasets ({TRAIN_CSV}, {TEST_CSV}): {e}")

for name, df in (("train", train_df), ("test", test_df)):
    if "text" not in df.columns or "label" not in df.columns:
        raise SystemExit(f"{name} dataset must contain 'text' and 'label' columns.")

train_texts = train_df["text"].fillna("").astype(str).tolist()
train_labels = train_df["label"].astype(int).tolist()
test_texts = test_df["text"].fillna("").astype(str).tolist()
test_labels = test_df["label"].astype(int).tolist()

print(f"Loaded {len(train_texts)} train rows and {len(test_texts)} test rows.")

tokenizer = DistilBertTokenizerFast.from_pretrained(MODEL_NAME)


class ScamDataset(Dataset):
    def __init__(self, encodings, labels):
        self.encodings = encodings
        self.labels = labels

    def __getitem__(self, idx):
        item = {key: torch.tensor(val[idx], dtype=torch.long) for key, val in self.encodings.items()}
        item["labels"] = torch.tensor(self.labels[idx], dtype=torch.long)
        return item

    def __len__(self):
        return len(self.labels)


# Match fixed sequence length (128) used by convert_to_tflite.py and ScamDetector.kt
train_encodings = tokenizer(
    train_texts,
    truncation=True,
    padding="max_length",
    max_length=MAX_LENGTH,
)
test_encodings = tokenizer(
    test_texts,
    truncation=True,
    padding="max_length",
    max_length=MAX_LENGTH,
)

train_dataset = ScamDataset(train_encodings, train_labels)
test_dataset = ScamDataset(test_encodings, test_labels)


def compute_metrics(eval_pred):
    logits, labels = eval_pred
    preds = np.argmax(logits, axis=-1)
    labels = np.asarray(labels)
    tp = int(np.sum((preds == 1) & (labels == 1)))
    tn = int(np.sum((preds == 0) & (labels == 0)))
    fp = int(np.sum((preds == 1) & (labels == 0)))
    fn = int(np.sum((preds == 0) & (labels == 1)))
    total = max(len(labels), 1)
    accuracy = (tp + tn) / total
    precision = tp / (tp + fp) if (tp + fp) > 0 else 0.0
    recall = tp / (tp + fn) if (tp + fn) > 0 else 0.0
    f1 = (2 * precision * recall / (precision + recall)) if (precision + recall) > 0 else 0.0
    return {
        "accuracy": accuracy,
        "precision": precision,
        "recall": recall,
        "f1": f1,
    }


model = DistilBertForSequenceClassification.from_pretrained(MODEL_NAME, num_labels=2)

batch_size = min(16, max(1, len(train_dataset)))
steps_per_epoch = max(1, (len(train_dataset) + batch_size - 1) // batch_size)

# Support both transformers <4.41 (evaluation_strategy) and >=4.41 (eval_strategy)
ta_params = inspect.signature(TrainingArguments.__init__).parameters
eval_strategy_key = "eval_strategy" if "eval_strategy" in ta_params else "evaluation_strategy"

training_kwargs = {
    "output_dir": OUTPUT_DIR,
    "num_train_epochs": 5,
    "per_device_train_batch_size": batch_size,
    "per_device_eval_batch_size": min(16, max(1, len(test_dataset))),
    "warmup_ratio": 0.1,
    "weight_decay": 0.01,
    "logging_steps": max(1, steps_per_epoch // 2),
    eval_strategy_key: "epoch",
    "save_strategy": "epoch",
    "save_total_limit": 1,
    "load_best_model_at_end": True,
    "metric_for_best_model": "f1",
    "greater_is_better": True,
    "report_to": "none",
}

training_args = TrainingArguments(**training_kwargs)

trainer = Trainer(
    model=model,
    args=training_args,
    train_dataset=train_dataset,
    eval_dataset=test_dataset,
    compute_metrics=compute_metrics,
)

print("Starting training...")
trainer.train()

print("Evaluating best model on test dataset...")
eval_results = trainer.evaluate()
print("Evaluation metrics:", eval_results)

print(f"Saving model and tokenizer to {OUTPUT_DIR}...")
model.save_pretrained(OUTPUT_DIR)
tokenizer.save_pretrained(OUTPUT_DIR)

print("Training Complete! Run convert_to_tflite.py next to export for Android.")
