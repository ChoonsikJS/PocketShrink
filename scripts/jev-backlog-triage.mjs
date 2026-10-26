#!/usr/bin/env node
// scripts/jev-backlog-triage.mjs
// TypeSafe AI (typesafe.ai) Jev "System One" Decision & Crash Triage Engine
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(__dirname, '..');
const BACKLOG_PATH = path.join(ROOT_DIR, 'docs', 'backlog.md');

// 1. 보안 강화된 API 키 검색 (오직 Git 무시 대상 로컬 파일 및 환경변수에서만 로드)
function getApiKey() {
  if (process.env.TYPESAFE_API_KEY) {
    return { key: process.env.TYPESAFE_API_KEY.trim(), source: 'ENV_VAR (TYPESAFE_API_KEY)' };
  }

  const envPath = path.join(ROOT_DIR, '.env');
  if (fs.existsSync(envPath)) {
    const envContent = fs.readFileSync(envPath, 'utf8');
    const match = envContent.match(/^(?:TYPESAFE_API_KEY|typesafe\.api\.key)\s*=\s*["']?([^"'\r\n]+)["']?/im);
    if (match && match[1] && match[1] !== 'your_typesafe_api_key_here') {
      return { key: match[1].trim(), source: 'Local .env (Git-Ignored 🔒)' };
    }
  }

  const localPropsPath = path.join(ROOT_DIR, 'local.properties');
  if (fs.existsSync(localPropsPath)) {
    const propsContent = fs.readFileSync(localPropsPath, 'utf8');
    const match = propsContent.match(/^typesafe\.api\.key\s*=\s*(.+)$/m);
    if (match && match[1]) {
      return { key: match[1].trim(), source: 'local.properties (Git-Ignored 🔒)' };
    }
  }

  return { key: null, source: 'None (Local Heuristic Fallback)' };
}

// 2. Jev System One API 공통 호출기
// 2. Jev System One API 공통 호출기 (TypeSafe v1 규격 완벽 준수)
async function queryJevApi(apiKey, state, questions) {
  const url = 'https://api.typesafe.ai/v1/systemone';
  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${apiKey}`
    },
    body: JSON.stringify({
      model: 'jev-latest',
      state,
      questions
    }),
    signal: AbortSignal.timeout(8000)
  });

  if (!response.ok) {
    throw new Error(`HTTP ${response.status}: ${await response.text()}`);
  }

  const data = await response.json();
  return {
    source: 'JEV_API',
    model: data.model,
    answers: data.answers
  };
}

// 3-A. 백로그/요구사항 트리아지 Jev 질문
async function callJevBacklogTriage(apiKey, state, taskTitle) {
  const questions = {
    decision_type: {
      type: 'choice',
      instructions: 'What is the primary category of technical or product decision required?',
      criteria: {
        REQUIREMENT_ANALYSIS: 'Requirements, backlog planning',
        UI_UX_DESIGN_TOKEN: 'Tokens, UI styles',
        ARCHITECTURE_CORE: 'Architecture, Room, Zip, Storage',
        COMPOSE_IMPLEMENTATION: 'Compose UI implementation',
        QUALITY_VERIFICATION: 'Verification, tests, reviews'
      }
    },
    complexity_score: {
      type: 'score',
      instructions: 'How technically complex is this task?',
      criteria: [
        'Trivial 1-line change',
        'Simple styling change',
        'Moderate feature',
        'Complex architectural or data synchronization change'
      ]
    },
    needs_adr: {
      type: 'noul',
      instructions: 'Does this task require an Architecture Decision Record (ADR)?'
    }
  };

  // API 실패는 휴리스틱 답으로 바꾸지 않고 그대로 에러로 올린다 (실패를 판정 결과로 오인 방지)
  const apiRes = await queryJevApi(apiKey, `Task: ${taskTitle}\nContext:\n${state}`, questions);
  const answers = apiRes.answers;
  return {
    source: `JEV_API (${apiRes.model})`,
    results: {
      decision_type: answers.decision_type.choice,
      // score는 레벨 인덱스(0~3) → 1~10으로 환산
      complexity_score: Math.round(1 + answers.complexity_score.score * 3),
      needs_adr: answers.needs_adr.noul
    }
  };
}

// 3-B. 💥 크래시 로그 / 에러 스택트레이스 초고속 1차 판정 (Crash Triage)
async function callJevCrashTriage(apiKey, errorLog) {
  const questions = {
    fault_domain: {
      type: 'choice',
      instructions: 'Which architectural component or subsystem caused this crash or defect?',
      criteria: {
        ROOM_DATABASE: 'SQLite, Room, DAOs, schema mismatch',
        SCOPED_STORAGE_FS: 'File permissions, MediaStore, Scoped Storage',
        ZIP_COMPRESSION_ENGINE: 'Zip4j, compression, decompression, corrupted archive',
        COMPOSE_UI_RUNTIME: 'Recomposition loops, gesture jitter, UI state binding',
        NAVIGATION_ROUTING: 'NavHost, routing, backstack',
        COROUTINE_ASYNC_RACE: 'Async race conditions, coroutine scopes, deadlock',
        MEMORY_LEAK_OOM: 'Bitmap OOM, memory leaks'
      }
    },
    severity_score: {
      type: 'score',
      instructions: 'How severe is the impact of this issue on users?',
      criteria: [
        'Minor cosmetic glitch',
        'Noticeable lag or UI imperfection',
        'Major functional malfunction or data loss risk',
        'Fatal crash or permanent data corruption'
      ]
    },
    is_fatal_crash: {
      type: 'noul',
      instructions: 'Is this an immediate fatal crash causing app termination or data loss?'
    },
    recommended_action: {
      type: 'choice',
      instructions: 'What is the immediate recommended technical action?',
      criteria: {
        FIX_SQL_QUERY_OR_SCHEMA: 'Update Room DAO or database query',
        HANDLE_STORAGE_IO_EXCEPTION: 'Fix storage file handling or IO stream',
        FIX_COMPOSE_RECOMPOSITION: 'Optimize Compose state or gesture handling',
        UPDATE_MVI_VIEWMODEL: 'Fix MVI event or ViewModel logic',
        CHECK_COROUTINE_SCOPE: 'Fix Coroutine race condition or scope'
      }
    }
  };

  const apiRes = await queryJevApi(apiKey, `Android Crash Log / Stacktrace:\n${errorLog}`, questions);
  const answers = apiRes.answers;
  return {
    source: `JEV_API (${apiRes.model})`,
    results: {
      fault_domain: answers.fault_domain.choice,
      severity_score: Math.round(1 + answers.severity_score.score * 3),
      is_fatal_crash: answers.is_fatal_crash.noul,
      recommended_action: answers.recommended_action.choice
    }
  };
}

// 4. 로컬 휴리스틱 폴백 엔진 (백로그용)
function heuristicBacklogDecision(title, desc) {
  const text = (title + ' ' + desc).toLowerCase();

  let decisionType = 'ARCHITECTURE_CORE';
  let complexity = 5;
  let needsAdr = 0.2;

  if (text.includes('디자인') || text.includes('토큰') || text.includes('ux') || text.includes('ui/ux') || text.includes('모션') || text.includes('스프링 팝') || text.includes('아이콘') || text.includes('에셋')) {
    decisionType = 'UI_UX_DESIGN_TOKEN';
    complexity = 4;
    needsAdr = 0.1;
  } else if (text.includes('compose') || text.includes('screen') || text.includes('뷰어') || text.includes('버튼') || text.includes('다이얼로그') || text.includes('바텀시트') || text.includes('그리드') || text.includes('화면')) {
    decisionType = 'COMPOSE_IMPLEMENTATION';
    complexity = 6;
    needsAdr = 0.3;
  } else if (text.includes('검증') || text.includes('review') || text.includes('qa') || text.includes('테스트 통과') || text.includes('크래시 덤프')) {
    decisionType = 'QUALITY_VERIFICATION';
    complexity = 3;
    needsAdr = 0.05;
  } else if (text.includes('요구사항') || text.includes('회의록') || text.includes('기획') || text.includes('백로그') || text.includes('스프린트') || text.includes('분석')) {
    decisionType = 'REQUIREMENT_ANALYSIS';
    complexity = 4;
    needsAdr = 0.8;
  } else if (text.includes('room') || text.includes('db') || text.includes('zip') || text.includes('압축') || text.includes('dao') || text.includes('동기화') || text.includes('mediastore') || text.includes('스토리지') || text.includes('fileprovider') || text.includes('캐시')) {
    decisionType = 'ARCHITECTURE_CORE';
    complexity = 8;
    needsAdr = 0.75;
  }

  return {
    decision_type: decisionType,
    complexity_score: complexity,
    needs_adr: needsAdr
  };
}

// 5. 💥 로컬 휴리스틱 폴백 엔진 (크래시 로그용)
function heuristicCrashDecision(logText) {
  const text = logText.toLowerCase();

  let domain = 'ROOM_DATABASE';
  let severity = 8;
  let isFatal = 0.9;
  let action = 'FIX_SQL_QUERY_OR_SCHEMA';

  if (text.includes('sqliteexception') || text.includes('too many sql variables') || text.includes('no such table') || text.includes('room') || text.includes('dao')) {
    domain = 'ROOM_DATABASE';
    severity = 9;
    isFatal = 0.95;
    action = 'FIX_SQL_QUERY_OR_SCHEMA';
  } else if (text.includes('filenotfoundexception') || text.includes('securityexception') || text.includes('scopedstorage') || text.includes('openinputstream') || text.includes('mediastore') || text.includes('eacces')) {
    domain = 'SCOPED_STORAGE_FS';
    severity = 8;
    isFatal = 0.9;
    action = 'HANDLE_STORAGE_IO_EXCEPTION';
  } else if (text.includes('zipexception') || text.includes('crc32') || text.includes('zip4j') || text.includes('archive')) {
    domain = 'ZIP_COMPRESSION_ENGINE';
    severity = 8;
    isFatal = 0.85;
    action = 'HANDLE_STORAGE_IO_EXCEPTION';
  } else if (text.includes('recomposition') || text.includes('concurrentmodificationexception') || text.includes('compose') || text.includes('modifier') || text.includes('illegalstateexception: reading a state that was created')) {
    domain = 'COMPOSE_UI_RUNTIME';
    severity = 7;
    isFatal = 0.8;
    action = 'FIX_COMPOSE_RECOMPOSITION';
  } else if (text.includes('navigation destination') || text.includes('navhost') || text.includes('navcontroller')) {
    domain = 'NAVIGATION_ROUTING';
    severity = 7;
    isFatal = 0.85;
    action = 'UPDATE_MVI_VIEWMODEL';
  } else if (text.includes('outofmemoryerror') || text.includes('oom') || text.includes('bitmap')) {
    domain = 'MEMORY_LEAK_OOM';
    severity = 10;
    isFatal = 1.0;
    action = 'HANDLE_STORAGE_IO_EXCEPTION';
  } else if (text.includes('jobcancellationexception') || text.includes('coroutine')) {
    domain = 'COROUTINE_ASYNC_RACE';
    severity = 6;
    isFatal = 0.6;
    action = 'CHECK_COROUTINE_SCOPE';
  }

  return {
    fault_domain: domain,
    severity_score: severity,
    is_fatal_crash: isFatal,
    recommended_action: action
  };
}

// 6. docs/backlog.md 파싱 함수
function parseBacklogTasks(markdown) {
  const lines = markdown.split('\n');
  const tasks = [];
  let currentSection = '';

  for (const line of lines) {
    if (line.startsWith('### ')) {
      currentSection = line.replace('### ', '').trim();
    }
    const checkboxMatch = line.match(/^-\s*\[([ xX])\]\s*\*\*`([^`]+)`\*\*\s*(.*)/);
    if (checkboxMatch) {
      tasks.push({
        id: checkboxMatch[2],
        isDone: checkboxMatch[1].toLowerCase() === 'x',
        section: currentSection,
        title: checkboxMatch[3].replace(/\([^)]*\)/g, '').trim(),
        raw: line
      });
      continue;
    }

    const tableMatch = line.match(/^\|\s*\*\*`([^`]+)`\*\*\s*\|\s*([^|]+)\|\s*([^|]+)\|\s*([^|]+)\|\s*([^|]+)\|\s*([^|]+)\|/);
    if (tableMatch) {
      const status = tableMatch[6].trim();
      tasks.push({
        id: tableMatch[1].trim(),
        isDone: status.toLowerCase().includes('done') || status.includes('✅'),
        priority: tableMatch[2].trim(),
        category: tableMatch[3].trim(),
        originalAssignee: tableMatch[4].trim(),
        section: currentSection,
        title: tableMatch[5].trim(),
        raw: line
      });
    }
  }

  return tasks;
}

// 7. 메인 CLI 진입점
async function main() {
  const args = process.argv.slice(2);
  const command = args[0] || 'backlog';
  const apiKeyInfo = getApiKey();
  const apiKey = apiKeyInfo.key;

  console.log(`\n================================================================`);
  console.log(`⚡ TypeSafe AI "Jev" Decision Engine — Android Triage`);
  console.log(`   Endpoint   : https://api.typesafe.ai/v1/systemone`);
  console.log(`   Auth Status: ${apiKey ? `🔑 API Key Loaded [${apiKey.slice(0, 4)}...${apiKey.slice(-3)}]` : '⚠️ No API Key'}`);
  console.log(`   Key Source : 🛡️  ${apiKeyInfo.source}`);
  console.log(`================================================================\n`);

  // 명령 A: crash 트리아지
  if (command === 'crash') {
    let errorLog = '';
    const fileIndex = args.indexOf('--file');
    if (fileIndex !== -1 && args[fileIndex + 1]) {
      const filePath = path.resolve(process.cwd(), args[fileIndex + 1]);
      if (!fs.existsSync(filePath)) {
        console.error(`❌ Crash log file not found at: ${filePath}`);
        process.exit(1);
      }
      errorLog = fs.readFileSync(filePath, 'utf8');
    } else {
      errorLog = args.slice(1).join(' ');
    }

    if (!errorLog) {
      console.error('❌ Error: Please provide crash log text or --file <path>');
      console.error('   Example: node jev-backlog-triage.mjs crash "java.lang.NullPointerException at..."');
      process.exit(1);
    }

    console.log(`🚨 [Jev System One Crash Triage Initialized]`);
    console.log(`   Target Log Preview: "${errorLog.slice(0, 100).replace(/\r?\n/g, ' ')}..."\n`);

    const result = apiKey
      ? await callJevCrashTriage(apiKey, errorLog)
      : { source: 'LOCAL_FALLBACK', results: heuristicCrashDecision(errorLog) };

    renderCrashResult(result);
    return;
  }

  // 명령 B: query 트리아지
  if (command === 'query') {
    const userQuery = args.slice(1).join(' ');
    if (!userQuery) {
      console.error('❌ Error: Please provide query text. Example: node jev-backlog-triage.mjs query "신규 기능 설명..."');
      process.exit(1);
    }

    console.log(`🔍 [Analyzing User Requirement / Query]`);
    console.log(`   "${userQuery}"\n`);

    const result = apiKey 
      ? await callJevBacklogTriage(apiKey, userQuery, 'Ad-hoc Requirement')
      : { source: 'LOCAL_FALLBACK', results: heuristicBacklogDecision(userQuery, '') };

    renderSingleResult('AD-HOC-TASK', userQuery, result);
    return;
  }

  // 명령 D: backlog 트리아지
  if (command === 'backlog' || command === 'triage') {
    if (!fs.existsSync(BACKLOG_PATH)) {
      console.error(`❌ Backlog file not found at: ${BACKLOG_PATH}`);
      process.exit(1);
    }

    const backlogContent = fs.readFileSync(BACKLOG_PATH, 'utf8');
    const tasks = parseBacklogTasks(backlogContent);
    const showAll = args.includes('--all');
    const targetTasks = showAll ? tasks : tasks.filter(t => !t.isDone);

    console.log(`📋 Total Tasks Found: ${tasks.length} (Active/Pending: ${tasks.filter(t => !t.isDone).length}, Completed: ${tasks.filter(t => t.isDone).length})`);
    console.log(`🎯 Triaging Target Tasks: ${targetTasks.length} task(s)\n`);

    const triageResults = [];
    for (const task of targetTasks) {
      const decision = apiKey
        ? await callJevBacklogTriage(apiKey, task.title, task.id)
        : { source: 'LOCAL_FALLBACK', results: heuristicBacklogDecision(task.id, task.title) };

      triageResults.push({ task, decision });
    }

    renderBacklogReport(triageResults);
    return;
  }

  console.error(`❌ Unknown command: ${command}. Usage: node scripts/jev-backlog-triage.mjs backlog [--all] | query "<text>" | crash "<log>" | crash --file <path>`);
  process.exit(1);
}

// 8. 💥 크래시 결과 전용 렌더링
function renderCrashResult(result) {
  const d = result.results;
  const isFatal = d.is_fatal_crash >= 0.7;

  console.log(`----------------------------------------------------------------`);
  console.log(`💥 CRASH TRIAGE RESULT (System One 70ms Evaluation)`);
  console.log(`----------------------------------------------------------------`);
  console.log(`🏷️  Fault Domain     : [ ${d.fault_domain} ]`);
  console.log(`📊 Severity Score   : ${d.severity_score} / 10 ${d.severity_score >= 8 ? '🔥 CRITICAL' : '⚠️ WARNING'}`);
  console.log(`🚨 Fatal Shutdown   : ${(d.is_fatal_crash * 100).toFixed(1)}% ${isFatal ? '☠️ (Immediate App Crash)' : '🟡 (Handled/Recoverable)'}`);
  console.log(`🛠️  Recommended Action: ${d.recommended_action}`);
  console.log(`⚡ Triage Source    : ${result.source}`);
  console.log(`----------------------------------------------------------------\n`);
}

function renderSingleResult(id, title, result) {
  const d = result.results;
  console.log(`----------------------------------------------------------------`);
  console.log(`📌 Task ID: ${id}`);
  console.log(`📝 Description: ${title}`);
  console.log(`🎯 Decision Type   : ${d.decision_type}`);
  console.log(`📊 Complexity Score: ${d.complexity_score} / 10`);
  console.log(`🏛️ Needs ADR (Prob): ${(d.needs_adr * 100).toFixed(1)}% ${d.needs_adr >= 0.5 ? '⚠️ (ADR Recommended)' : ''}`);
  console.log(`⚡ Engine Source   : ${result.source}`);
  console.log(`----------------------------------------------------------------\n`);
}

function renderBacklogReport(results) {
  console.log(`### 📊 Jev System One Triage Report\n`);
  console.log(`| Task ID | Task Title | Decision Type | Complexity | Needs ADR |`);
  console.log(`| :--- | :--- | :--- | :---: | :---: |`);

  for (const item of results) {
    const t = item.task;
    const d = item.decision.results;
    const adrTag = d.needs_adr >= 0.5 ? '⚠️ YES' : 'NO';
    console.log(`| **\`${t.id}\`** | ${t.title.slice(0, 40)}... | \`${d.decision_type}\` | ${d.complexity_score}/10 | ${adrTag} |`);
  }

  console.log(`\n### 🗂️ 결정 유형별 태스크`);
  const typeGroups = {};
  for (const item of results) {
    const type = item.decision.results.decision_type;
    if (!typeGroups[type]) typeGroups[type] = [];
    typeGroups[type].push(item);
  }

  for (const [type, list] of Object.entries(typeGroups)) {
    console.log(`\n• **${type}** (${list.length}건):`);
    for (const item of list) {
      console.log(`  - [${item.task.id}] ${item.task.title} (복잡도: ${item.decision.results.complexity_score}/10)`);
    }
  }
  console.log('\n');
}

main().catch(err => {
  console.error('❌ 실행 실패 (판정 결과 없음):', err.message);
  process.exit(1);
});
