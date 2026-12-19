
# URL Shortener - Traffic Generator
$BaseUrl = "http://localhost:8080"
$CreatedCodes = @()

Write-Host "`nStarting URL Shortener traffic simulation..." -ForegroundColor Cyan

function Pause {
    Start-Sleep -Milliseconds (Get-Random -Minimum 300 -Maximum 1200)
}

function Test-Request($Description, $Action) {
    try {
        & $Action
        Write-Host "[OK] $Description" -ForegroundColor Green
    }
    catch {
        $status = "Error"
        if ($_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode
        }
        Write-Host "[$status] $Description" -ForegroundColor Yellow
    }
}

# Run 6 traffic cycles
for ($i = 1; $i -le 6; $i++) {

    Write-Host "`n========== CYCLE $i ==========" -ForegroundColor Cyan

    # 1. Create URLs
    for ($j = 1; $j -le 3; $j++) {
        Test-Request "POST - Create URL" {
            $body = @{
                originalUrl = "https://example.com/page/$i-$j"
            } | ConvertTo-Json

            $result = Invoke-RestMethod `
                -Uri "$BaseUrl/api/urls" `
                -Method POST `
                -ContentType "application/json" `
                -Body $body

            if ($result.shortCode) {
                $script:CreatedCodes += $result.shortCode
            }
        }
        Pause
    }

    # 2. Retrieve URL information
    if ($CreatedCodes.Count -gt 0) {
        $code = Get-Random -InputObject $CreatedCodes

        Test-Request "GET - Retrieve URL information" {
            Invoke-RestMethod "$BaseUrl/api/urls/$code" | Out-Null
        }
        Pause

        # 3. Test redirect
        Test-Request "GET - Redirect short URL" {
            $response = Invoke-WebRequest `
                -Uri "$BaseUrl/$code" `
                -MaximumRedirection 0 `
                -UseBasicParsing `
                -ErrorAction Stop

            if ([int]$response.StatusCode -ne 302) {
                throw "Expected redirect, received $($response.StatusCode)"
            }
        }
        Pause
    }

    # 4. Invalid URL (expected 400)
    Test-Request "POST - Invalid URL" {
        Invoke-RestMethod `
            -Uri "$BaseUrl/api/urls" `
            -Method POST `
            -ContentType "application/json" `
            -Body '{"originalUrl":""}'
    }
    Pause

    # 5. Non-existent short code (expected 404)
    Test-Request "GET - Non-existent URL" {
        Invoke-RestMethod "$BaseUrl/api/urls/doesnotexist123"
    }
    Pause

    # 6. Delete a URL (expected success)
    if ($CreatedCodes.Count -gt 0) {
        $codeToDelete = $CreatedCodes[-1]

        Test-Request "DELETE - Remove URL" {
            Invoke-RestMethod `
                -Uri "$BaseUrl/api/urls/$codeToDelete" `
                -Method DELETE
        }

        $CreatedCodes = @($CreatedCodes | Where-Object { $_ -ne $codeToDelete })
    }

    Start-Sleep -Seconds 2
}

Write-Host "`nTraffic simulation completed!" -ForegroundColor Cyan
Write-Host "Remaining created URLs: $($CreatedCodes.Count)"
