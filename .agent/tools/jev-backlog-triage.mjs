#!/usr/bin/env node
// .agent/tools/jev-backlog-triage.mjs
// TypeSafe AI (typesafe.ai) Jev "System One" Decision & Crash Triage Engine
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import { execSync } from 'child_process';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(__dirname, '..', '..');
const BACKLOG_PATH = path.join(ROOT_DIR, 'docs', 'backlog.md');

// 1. 보안 강화된 API 키 검색 (오직 Git 무시 대상 로컬 파일 및 환경변수에서만 로드)
function getApiKey() {
  if (process.env.TYPESAFE_API_KEY) {
    return { key: process.env.TYPESAFE_API_KEY.trim(), source: 'ENV_VAR (TYPESAFE_API_KEY)' };
  }

  const envPath = path.join(ROOT_DIR, '.env');
  if (fs.existsSync(envPath)) {
    const envContent = fs.readFileSync(envPath, 'utf8');
    const match = envContent.match(/^TYPESAFE_API_KEY\s*=\s*["']?([^"'\r\n]+)["']?/m);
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

  const localConfigPath = path.join(ROOT_DIR, '.agent', 'config.local.yml');
  if (fs.existsSync(localConfigPath)) {
    const localContent = fs.readFileSync(localConfigPath, 'utf8');
    const match = localContent.match(/typesafe_api_key:\s*["']?([^"'\r\n]+)["']?/);
    if (match && match[1]) {
      return { key: match[1].trim(), source: '.agent/config.local.yml (Git-Ignored 🔒)' };
    }
  }

  return { key: null, source: 'None (Local Heuristic Fallback)' };
}

// 2. Jev System One API 공통 호출기
async function queryJevApi(apiKey, state, questions) {
  const url = 'https://api.typesafe.ai/v1/systemone';
  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${apiKey}`
    },
    body: JSON.stringify({ state, questions }),
    signal: AbortSignal.timeout(5000)
  });

  if (!response.ok) {
    throw new Error(`HTTP ${response.status}: ${await response.text()}`);
  }

  const data = await response.json();
  return {
    source: 'JEV_API',
    results: data.results || data
  };
}

// 3-A. 백로그/요구사항 트리아지 Jev 질문
async function callJevBacklogTriage(apiKey, state, taskTitle) {
  const questions = [
    {
      type: 'choice',
      name: 'assigned_agent',
      question: 'Which AI agent is best suited to make decisions and lead implementation for this task?',
      options: ['scrum_secretary', 'ui_ux_designer', 'android_core_dev', 'android_ui_dev', 'code-reviewer']
    },
    {
      type: 'choice',
      name: 'decision_type',
      question: 'What is the primary category of technical or product decision required?',
      options: ['REQUIREMENT_ANALYSIS', 'UI_UX_DESIGN_TOKEN', 'ARCHITECTURE_CORE', 'COMPOSE_IMPLEMENTATION', 'QUALITY_VERIFICATION']
    },
    {
      type: 'score',
      name: 'complexity_score',
      question: 'Rate the technical complexity of this task on a scale from 1 to 10.',
      scale: [1, 10]
    },
    {
      type: 'noul',
      name: 'needs_adr',
      question: 'Does this task require an Architecture Decision Record (ADR)?'
    }
  ];

  try {
    return await queryJevApi(apiKey, `Task: ${taskTitle}\nContext:\n${state}`, questions);
  } catch (err) {
    return {
      source: 'LOCAL_FALLBACK',
      error: err.message,
      results: heuristicBacklogDecision(taskTitle, state)
    };
  }
}

// 3-B. 💥 크래시 로그 / 에러 스택트레이스 초고속 1차 판정 (Crash Triage)
async function callJevCrashTriage(apiKey, errorLog) {
  const questions = [
    {
      type: 'choice',
      name: 'fault_domain',
      question: 'Which architectural component or subsystem caused this crash/error?',
      options: [
        'ROOM_DATABASE',
        'SCOPED_STORAGE_FS',
        'ZIP_COMPRESSION_ENGINE',
        'COMPOSE_UI_RUNTIME',
        'NAVIGATION_ROUTING',
        'COROUTINE_ASYNC_RACE',
        'MEMORY_LEAK_OOM'
      ]
    },
    {
      type: 'choice',
      name: 'assigned_agent',
      question: 'Which specialized engineer must take ownership of debugging and fixing this error?',
      options: ['android_core_dev', 'android_ui_dev', 'code-reviewer']
    },
    {
      type: 'score',
      name: 'severity_score',
      question: 'Rate the severity and crash impact of this issue from 1 (minor glitch) to 10 (fatal crash/data loss).',
      scale: [1, 10]
    },
    {
      type: 'noul',
      name: 'is_fatal_crash',
      question: 'Is this an immediate fatal crash causing app termination?'
    },
    {
      type: 'choice',
      name: 'recommended_action',
      question: 'What is the immediate recommended technical action?',
      options: [
        'FIX_SQL_QUERY_OR_SCHEMA',
        'HANDLE_STORAGE_IO_EXCEPTION',
        'FIX_COMPOSE_RECOMPOSITION',
        'UPDATE_MVI_VIEWMODEL',
        'CHECK_COROUTINE_SCOPE'
      ]
    }
  ];

  try {
    return await queryJevApi(apiKey, `Android Crash Log / Stacktrace:\n${errorLog}`, questions);
  } catch (err) {
    return {
      source: 'LOCAL_FALLBACK',
      error: err.message,
      results: heuristicCrashDecision(errorLog)
    };
  }
}

// 4. 로컬 휴리스틱 폴백 엔진 (백로그용)
function heuristicBacklogDecision(title, desc) {
  const text = (title + ' ' + desc).toLowerCase();

  let agent = 'android_core_dev';
  let decisionType = 'ARCHITECTURE_CORE';
  let complexity = 5;
  let needsAdr = 0.2;

  if (text.includes('디자인') || text.includes('토큰') || text.includes('ux') || text.includes('ui/ux') || text.includes('모션') || text.includes('스프링 팝') || text.includes('아이콘') || text.includes('에셋')) {
    agent = 'ui_ux_designer';
    decisionType = 'UI_UX_DESIGN_TOKEN';
    complexity = 4;
    needsAdr = 0.1;
  } else if (text.includes('compose') || text.includes('screen') || text.includes('뷰어') || text.includes('버튼') || text.includes('다이얼로그') || text.includes('바텀시트') || text.includes('그리드') || text.includes('화면')) {
    agent = 'android_ui_dev';
    decisionType = 'COMPOSE_IMPLEMENTATION';
    complexity = 6;
    needsAdr = 0.3;
  } else if (text.includes('검증') || text.includes('review') || text.includes('qa') || text.includes('테스트 통과') || text.includes('크래시 덤프')) {
    agent = 'code-reviewer';
    decisionType = 'QUALITY_VERIFICATION';
    complexity = 3;
    needsAdr = 0.05;
  } else if (text.includes('요구사항') || text.includes('회의록') || text.includes('기획') || text.includes('백로그') || text.includes('스프린트') || text.includes('분석')) {
    agent = 'scrum_secretary';
    decisionType = 'REQUIREMENT_ANALYSIS';
    complexity = 4;
    needsAdr = 0.8;
  } else if (text.includes('room') || text.includes('db') || text.includes('zip') || text.includes('압축') || text.includes('dao') || text.includes('동기화') || text.includes('mediastore') || text.includes('스토리지') || text.includes('fileprovider') || text.includes('캐시')) {
    agent = 'android_core_dev';
    decisionType = 'ARCHITECTURE_CORE';
    complexity = 8;
    needsAdr = 0.75;
  }

  return {
    assigned_agent: agent,
    decision_type: decisionType,
    complexity_score: complexity,
    needs_adr: needsAdr
  };
}

// 5. 💥 로컬 휴리스틱 폴백 엔진 (크래시 로그용)
function heuristicCrashDecision(logText) {
  const text = logText.toLowerCase();

  let domain = 'ROOM_DATABASE';
  let agent = 'android_core_dev';
  let severity = 8;
  let isFatal = 0.9;
  let action = 'FIX_SQL_QUERY_OR_SCHEMA';

  if (text.includes('sqliteexception') || text.includes('too many sql variables') || text.includes('no such table') || text.includes('room') || text.includes('dao')) {
    domain = 'ROOM_DATABASE';
    agent = 'android_core_dev';
    severity = 9;
    isFatal = 0.95;
    action = 'FIX_SQL_QUERY_OR_SCHEMA';
  } else if (text.includes('filenotfoundexception') || text.includes('securityexception') || text.includes('scopedstorage') || text.includes('openinputstream') || text.includes('mediastore') || text.includes('eacces')) {
    domain = 'SCOPED_STORAGE_FS';
    agent = 'android_core_dev';
    severity = 8;
    isFatal = 0.9;
    action = 'HANDLE_STORAGE_IO_EXCEPTION';
  } else if (text.includes('zipexception') || text.includes('crc32') || text.includes('zip4j') || text.includes('archive')) {
    domain = 'ZIP_COMPRESSION_ENGINE';
    agent = 'android_core_dev';
    severity = 8;
    isFatal = 0.85;
    action = 'HANDLE_STORAGE_IO_EXCEPTION';
  } else if (text.includes('recomposition') || text.includes('concurrentmodificationexception') || text.includes('compose') || text.includes('modifier') || text.includes('illegalstateexception: reading a state that was created')) {
    domain = 'COMPOSE_UI_RUNTIME';
    agent = 'android_ui_dev';
    severity = 7;
    isFatal = 0.8;
    action = 'FIX_COMPOSE_RECOMPOSITION';
  } else if (text.includes('navigation destination') || text.includes('navhost') || text.includes('navcontroller')) {
    domain = 'NAVIGATION_ROUTING';
    agent = 'android_ui_dev';
    severity = 7;
    isFatal = 0.85;
    action = 'UPDATE_MVI_VIEWMODEL';
  } else if (text.includes('outofmemoryerror') || text.includes('oom') || text.includes('bitmap')) {
    domain = 'MEMORY_LEAK_OOM';
    agent = 'android_core_dev';
    severity = 10;
    isFatal = 1.0;
    action = 'HANDLE_STORAGE_IO_EXCEPTION';
  } else if (text.includes('jobcancellationexception') || text.includes('coroutine')) {
    domain = 'COROUTINE_ASYNC_RACE';
    agent = 'android_core_dev';
    severity = 6;
    isFatal = 0.6;
    action = 'CHECK_COROUTINE_SCOPE';
  }

  return {
    fault_domain: domain,
    assigned_agent: agent,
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
  console.log(`⚡ TypeSafe AI "Jev" Decision Engine — Android Agent Triage`);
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

  // 명령 C: diff 트리아지 (최근 변경점 위험도 평가)
  if (command === 'diff') {
    try {
      const diffOutput = execSync('git diff HEAD~1 --stat', { encoding: 'utf8' }).trim();
      console.log(`🔎 [Inspecting Recent Git Diff]`);
      console.log(diffOutput || '(No commits to compare)');
      console.log('\n');
    } catch {
      console.log('⚠️ No git commit history found to diff.\n');
    }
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
  }
}

// 8. 💥 크래시 결과 전용 렌더링
function renderCrashResult(result) {
  const d = result.results;
  const isFatal = d.is_fatal_crash >= 0.7;

  console.log(`----------------------------------------------------------------`);
  console.log(`💥 CRASH TRIAGE RESULT (System One 70ms Evaluation)`);
  console.log(`----------------------------------------------------------------`);
  console.log(`🏷️  Fault Domain     : [ ${d.fault_domain} ]`);
  console.log(`🤖 Assigned Engineer: [ ${formatAgentName(d.assigned_agent)} ]`);
  console.log(`📊 Severity Score   : ${d.severity_score} / 10 ${d.severity_score >= 8 ? '🔥 CRITICAL' : '⚠️ WARNING'}`);
  console.log(`🚨 Fatal Shutdown   : ${(d.is_fatal_crash * 100).toFixed(1)}% ${isFatal ? '☠️ (Immediate App Crash)' : '🟡 (Handled/Recoverable)'}`);
  console.log(`🛠️  Recommended Action: ${d.recommended_action}`);
  console.log(`⚡ Triage Source    : ${result.source}`);
  console.log(`----------------------------------------------------------------\n`);
  console.log(`👉 [Next Action Plan]`);
  console.log(`   담당 에이전트 [${d.assigned_agent}]가 즉시 호출되어 해당 모듈(${d.fault_domain})의`);
  console.log(`   소스 코드를 열고 4단계 체계적 디버깅(/debug) 및 패치를 시작합니다.\n`);
}

function renderSingleResult(id, title, result) {
  const d = result.results;
  console.log(`----------------------------------------------------------------`);
  console.log(`📌 Task ID: ${id}`);
  console.log(`📝 Description: ${title}`);
  console.log(`🤖 Recommended Agent: [ ${formatAgentName(d.assigned_agent)} ]`);
  console.log(`🎯 Decision Type   : ${d.decision_type}`);
  console.log(`📊 Complexity Score: ${d.complexity_score} / 10`);
  console.log(`🏛️ Needs ADR (Prob): ${(d.needs_adr * 100).toFixed(1)}% ${d.needs_adr >= 0.5 ? '⚠️ (ADR Recommended)' : ''}`);
  console.log(`⚡ Engine Source   : ${result.source}`);
  console.log(`----------------------------------------------------------------\n`);
}

function renderBacklogReport(results) {
  console.log(`### 📊 Jev System One Agent Triage Report\n`);
  console.log(`| Task ID | Task Title | Assigned Agent | Decision Type | Complexity | Needs ADR |`);
  console.log(`| :--- | :--- | :--- | :--- | :---: | :---: |`);

  for (const item of results) {
    const t = item.task;
    const d = item.decision.results;
    const adrTag = d.needs_adr >= 0.5 ? '⚠️ YES' : 'NO';
    console.log(`| **\`${t.id}\`** | ${t.title.slice(0, 40)}... | **\`${d.assigned_agent}\`** | \`${d.decision_type}\` | ${d.complexity_score}/10 | ${adrTag} |`);
  }

  console.log(`\n### 👥 에이전트별 의사결정 권고 및 액션 분배`);
  const agentGroups = {};
  for (const item of results) {
    const agent = item.decision.results.assigned_agent;
    if (!agentGroups[agent]) agentGroups[agent] = [];
    agentGroups[agent].push(item);
  }

  for (const [agent, list] of Object.entries(agentGroups)) {
    console.log(`\n• **${formatAgentName(agent)}** (${list.length}건):`);
    for (const item of list) {
      console.log(`  - [${item.task.id}] ${item.task.title} (복잡도: ${item.decision.results.complexity_score}/10)`);
    }
  }
  console.log('\n');
}

function formatAgentName(agent) {
  const map = {
    'scrum_secretary': '📝 scrum_secretary (서기/기획)',
    'ui_ux_designer': '🎨 ui_ux_designer (디자인/토큰)',
    'android_core_dev': '⚙️ android_core_dev (코어/아키텍처, Pro 모델)',
    'android_ui_dev': '📱 android_ui_dev (Compose UI)',
    'code-reviewer': '🔍 code-reviewer (품질/리뷰)'
  };
  return map[agent] || agent;
}

main().catch(err => {
  console.error('Fatal execution error:', err);
  process.exit(1);
});
