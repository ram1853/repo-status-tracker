resource "aws_dynamodb_table" "registration-detail-table" {
  name           = "RegistrationDetail"
  billing_mode   = "PAY_PER_REQUEST"
  hash_key       = "repo"

  attribute {
    name = "repo"
    type = "S"
  }
}
