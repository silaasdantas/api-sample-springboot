#!/usr/bin/env bash
set -euo pipefail

REGION="${AWS_DEFAULT_REGION:-us-east-1}"
MAIN_QUEUE="sqs-monitoring-credit-operation.fifo"
DLQ="sqs-monitoring-credit-operation-dlq.fifo"
OPERATION_TABLE="credit-operation-local"
PROCESSING_TABLE="credit-operation-processing-local"

awslocal sqs create-queue \
  --queue-name "$DLQ" \
  --attributes FifoQueue=true,ContentBasedDeduplication=false,MessageRetentionPeriod=345600,VisibilityTimeout=60

DLQ_URL="$(awslocal sqs get-queue-url --queue-name "$DLQ" --query QueueUrl --output text)"
DLQ_ARN="$(awslocal sqs get-queue-attributes --queue-url "$DLQ_URL" --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)"

awslocal sqs create-queue \
  --queue-name "$MAIN_QUEUE" \
  --attributes "FifoQueue=true,ContentBasedDeduplication=false,MessageRetentionPeriod=345600,VisibilityTimeout=60,RedrivePolicy={\"deadLetterTargetArn\":\"$DLQ_ARN\",\"maxReceiveCount\":\"5\"}"

awslocal dynamodb create-table \
  --table-name "$OPERATION_TABLE" \
  --attribute-definitions AttributeName=PK,AttributeType=S AttributeName=SK,AttributeType=S \
  --key-schema AttributeName=PK,KeyType=HASH AttributeName=SK,KeyType=RANGE \
  --billing-mode PAY_PER_REQUEST

awslocal dynamodb create-table \
  --table-name "$PROCESSING_TABLE" \
  --attribute-definitions AttributeName=PK,AttributeType=S AttributeName=SK,AttributeType=S \
  --key-schema AttributeName=PK,KeyType=HASH AttributeName=SK,KeyType=RANGE \
  --billing-mode PAY_PER_REQUEST

awslocal dynamodb update-time-to-live \
  --table-name "$PROCESSING_TABLE" \
  --time-to-live-specification Enabled=true,AttributeName=expiresAt

echo "LocalStack resources created in $REGION"
