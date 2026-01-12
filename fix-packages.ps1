# 批量修改package声明
$files = @(
    "src\main\java\com\xr\positiveaiagent\PositiveAiAgentApplication.java",
    "src\main\java\com\xr\positiveaiagent\app\LoveApp.java",
    "src\main\java\com\xr\positiveaiagent\chatmemory\FileBasedChatMemory.java",
    "src\main\java\com\xr\positiveaiagent\chatmemory\MybatisPlusChatMemory.java",
    "src\main\java\com\xr\positiveaiagent\chatmemory\MySQLChatMemory.java",
    "src\main\java\com\xr\positiveaiagent\chatmemory\SimpleInMemoryChatMemory.java",
    "src\main\java\com\xr\positiveaiagent\common\BaseResponse.java",
    "src\main\java\com\xr\positiveaiagent\common\DeleteRequest.java",
    "src\main\java\com\xr\positiveaiagent\common\PageRequest.java",
    "src\main\java\com\xr\positiveaiagent\common\ResultUtils.java",
    "src\main\java\com\xr\positiveaiagent\config\CorsConfig.java",
    "src\main\java\com\xr\positiveaiagent\config\DataSourceConfig.java",
    "src\main\java\com\xr\positiveaiagent\config\JsonConfig.java",
    "src\main\java\com\xr\positiveaiagent\config\MyBatisPlusConfig.java",
    "src\main\java\com\xr\positiveaiagent\config\OllamaConfig.java",
    "src\main\java\com\xr\positiveaiagent\config\PgVectorVectorStoreConfig.java",
    "src\main\java\com\xr\positiveaiagent\config\QwenConfig.java",
    "src\main\java\com\xr\positiveaiagent\constant\FileConstant.java",
    "src\main\java\com\xr\positiveaiagent\constant\UserConstant.java",
    "src\main\java\com\xr\positiveaiagent\controller\AiController.java",
    "src\main\java\com\xr\positiveaiagent\controller\FileResourceController.java",
    "src\main\java\com\xr\positiveaiagent\controller\helloworld.java",
    "src\main\java\com\xr\positiveaiagent\demo\invoke\OllamaAiInvoke.java",
    "src\main\java\com\xr\positiveaiagent\demo\invoke\SpringAiAiInvoke.java",
    "src\main\java\com\xr\positiveaiagent\demo\rag\MultiQueryExpanderDemo.java",
    "src\main\java\com\xr\positiveaiagent\domain\ChatMemory.java",
    "src\main\java\com\xr\positiveaiagent\domain\request\QwenMultiModalRequest.java",
    "src\main\java\com\xr\positiveaiagent\domain\request\QwenTextRequest.java",
    "src\main\java\com\xr\positiveaiagent\domain\response\QwenResponse.java",
    "src\main\java\com\xr\positiveaiagent\exception\BusinessException.java",
    "src\main\java\com\xr\positiveaiagent\exception\ErrorCode.java",
    "src\main\java\com\xr\positiveaiagent\exception\GlobalExceptionHandler.java",
    "src\main\java\com\xr\positiveaiagent\exception\ThrowUtils.java",
    "src\main\java\com\xr\positiveaiagent\mapper\ChatMemoryMapper.java",
    "src\main\java\com\xr\positiveaiagent\mapper\UserMapper.java",
    "src\main\java\com\xr\positiveaiagent\model\dto\user\UserAddRequest.java",
    "src\main\java\com\xr\positiveaiagent\model\dto\user\UserLoginRequest.java",
    "src\main\java\com\xr\positiveaiagent\model\dto\user\UserQueryRequest.java",
    "src\main\java\com\xr\positiveaiagent\model\dto\user\UserRegisterRequest.java",
    "src\main\java\com\xr\positiveaiagent\model\dto\user\UserUpdateRequest.java",
    "src\main\java\com\xr\positiveaiagent\model\entity\User.java",
    "src\main\java\com\xr\positiveaiagent\model\enums\UserRoleEnum.java",
    "src\main\java\com\xr\positiveaiagent\model\vo\LoginUserVO.java",
    "src\main\java\com\xr\positiveaiagent\model\vo\UserVO.java",
    "src\main\java\com\xr\positiveaiagent\rag\LoveAppContextualQueryAugmenterFactory.java",
    "src\main\java\com\xr\positiveaiagent\rag\LoveAppDocumentLoader.java",
    "src\main\java\com\xr\positiveaiagent\rag\LoveAppRagCloudAdvisorConfig.java",
    "src\main\java\com\xr\positiveaiagent\rag\LoveAppRagCustomAdvisorFactory.java",
    "src\main\java\com\xr\positiveaiagent\rag\LoveAppVectorStoreConfig.java",
    "src\main\java\com\xr\positiveaiagent\rag\MyKeywordEnricher.java",
    "src\main\java\com\xr\positiveaiagent\rag\MyTokenTextSplitter.java",
    "src\main\java\com\xr\positiveaiagent\rag\QueryRewriter.java",
    "src\main\java\com\xr\positiveaiagent\rag\documentreader\GitHubDocumentLoader.java",
    "src\main\java\com\xr\positiveaiagent\service\UserService.java"
)

foreach ($file in $files) {
    if (Test-Path $file) {
        $content = Get-Content $file -Raw -Encoding UTF8
        $newContent = $content -replace 'package com\.xr\.positiveaiagent', 'package com.xr.positiveaiagent'
        Set-Content $file -Value $newContent -Encoding UTF8 -NoNewline
        Write-Host "已修改: $file"
    } else {
        Write-Host "文件不存在: $file" -ForegroundColor Yellow
    }
}

Write-Host "`n修改完成！" -ForegroundColor Green
