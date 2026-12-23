 import pandas as pd
from transformers import DistilBertTokenizerFast, DistilBertForSequenceClassification, Trainer, TrainingArguments
from torch.utils.data import Dataset
import torch
import os

os.environ["WANDB_DISABLED"] = "true"

print("Gram Rakshak AI - Training Script Started")

# Load Datasets
try:
    train_df = pd.read_csv("final_train_dataset.csv")
    test_df = pd.read_csv("final_test_dataset.csv")
except Exception as e:
    print("Could not load datasets:", e)
    exit(1)

model_name = "distilbert-base-uncased"
tokenizer = DistilBertTokenizerFast.from_pretrained(model_name)

class ScamDataset(Dataset):
    def __init__(self, encodings, labels):
        self.encodings = encodings
        self.labels = labels

    def __getitem__(self, idx):
        item = {key: torch.tensor(val[idx]) for key, val in self.encodings.items()}
        item['labels'] = torch.tensor(self.labels[idx])
        return item

    def __len__(self):
        return len(self.labels)

train_encodings = tokenizer(train_df['text'].tolist(), truncation=True, padding=True)
test_encodings = tokenizer(test_df['text'].tolist(), truncation=True, padding=True)

train_dataset = ScamDataset(train_encodings, train_df['label'].tolist())
test_dataset = ScamDataset(test_encodings, test_df['label'].tolist())

model = DistilBertForSequenceClassification.from_pretrained(model_name, num_labels=2)

training_args = TrainingArguments(
    output_dir='./gramai_fraud_model',
    num_train_epochs=3,
    per_device_train_batch_size=16,
    per_device_eval_batch_size=16,
    warmup_steps=500,
    weight_decay=0.01,
    logging_dir='./logs',
    logging_steps=10,
)

trainer = Trainer(
    model=model,
    args=training_args,
    train_dataset=train_dataset,
    eval_dataset=test_dataset
)

print("Starting training...")
trainer.train()

print("Saving model to gramai_fraud_model directory...")
model.save_pretrained('./gramai_fraud_model')
tokenizer.save_pretrained('./gramai_fraud_model')

print("Training Complete! The model can now be converted to TFLite for on-device inference.")
