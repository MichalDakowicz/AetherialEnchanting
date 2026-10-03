/** Load deterministic sources, author clips through the installed MCP, validate and capture native frames. */
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { resolve, join } from 'node:path';
import { pathToFileURL } from 'node:url';

const root = resolve(import.meta.dirname, '..');
const inline = process.argv.includes('--inline');
const tooling = process.argv.find((a,i)=>i>1&&!a.startsWith('--')) ?? 'C:/mc/tools/minecraft-blockbench-mcp';
const { Client } = await import(pathToFileURL(join(tooling, 'node_modules/@modelcontextprotocol/client/dist/index.mjs')));
const { StdioClientTransport } = await import(pathToFileURL(join(tooling, 'node_modules/@modelcontextprotocol/client/dist/stdio.mjs')));
const client = new Client({ name: 'aetherial-ritual-authoring', version: '1.0.0' });
await client.connect(new StdioClientTransport({ command: 'node',
    args: [join(tooling,'node_modules/@adhisang/minecraft-blockbench-mcp/dist/adapter/cli.js'),
        '--config',join(process.env.APPDATA,'minecraft-blockbench-mcp/config.json'),
        '--broker','--request-timeout-ms','600000'], stderr: 'pipe' }));
function decoded(result) {
    const text = result.content.filter(c=>c.type==='text').map(c=>c.text).join('\n');
    const data = JSON.parse(text);
    if (!data.ok) throw new Error(text);
    return data.result;
}
async function call(name,args={}) {
    return decoded(await client.callTool({name,arguments:args},{timeout:600000}));
}
const report=[];
try {
    for (let attempt=0;attempt<20;attempt++) {
        if ((await call('health')).plugin_connected) break;
        if (attempt===19) throw new Error('Blockbench plugin did not connect within 20 seconds');
        await new Promise(resolve=>setTimeout(resolve,1000));
    }
    if (!inline) {
        console.log('Waiting for repository-only file access confirmation inside Blockbench');
        await call('propose_scoped_directory',{path:root,reason:'Create and export requested Aetherial ritual models, animations and review frames'});
    }
    const rigs=JSON.parse(readFileSync(join(root,'tools/rituals/specification.json'),'utf8'));
    const art=join(root,'docs/ritual-design/art'); mkdirSync(art,{recursive:true});
    for (const r of rigs) {
        if (inline) {
            await call('create_geckolib_project',{modid:'aetherial',model_type:'Object',identifier:r.id,name:r.title});
            await call('set_texture_resolution',{width:16,height:16});
            const groups={};
            for (const bone of r.bones) {
                const pivot=bone.pivot;
                const group=await call('create_group',{name:bone.name,origin:[-pivot[0],pivot[1],pivot[2]],
                    ...(bone.parent?{parent_uuid:groups[bone.parent]}:{})});
                groups[bone.name]=group.uuid;
                if (!bone.cubes.length) continue;
                const created=await call('create_cubes',{cubes:bone.cubes.map((c,i)=>{
                    const [x,y,z]=c.origin;const [sx,sy,sz]=c.size;
                    return {name:bone.name+'_'+i,from:[-x-sx,y,z],to:[-x,y+sy,z+sz],
                        group_uuid:group.uuid,box_uv:false};
                })});
                const ids=created.cubes.map(c=>c.uuid);
                for (let i=0;i<ids.length;i++) {
                    const u=bone.cubes[i].color*2;
                    await call('set_cube_uv',{uuid:ids[i],box_uv:false,
                        faces:Object.fromEntries(['north','south','east','west','up','down'].map(f=>[f,{uv:[u,0,u+1,1]}]))});
                }
            }
            await call('assign_texture',{source:{kind:'data_url',data_url:'data:image/png;base64,'+
                readFileSync(join(root,'src/main/resources/assets/aetherial/textures/ritual/trace.png')).toString('base64')},
                name:'trace.png',apply_to:'all'});
        } else {
            await call('open_geckolib_model',{path:join(root,'tools/rituals',r.id+'.bbmodel')});
        }
        for (const clip of r.clips) await call('upsert_geckolib_animation',{...clip,replace:true});
        const assets=join(root,'src/main/resources/assets/aetherial/geckolib');
        const geo=join(assets,'models/ritual',r.id+'.geo.json');
        const animation=join(assets,'animations/ritual',r.id+'.animation.json');
        if (!inline) {
            await call('export_geckolib_model',{path:geo,overwrite:true});
            await call('export_geckolib_animations',{path:animation,overwrite:true});
            await call('save_project',{path:join(root,'tools/rituals',r.id+'.bbmodel'),overwrite:true});
        }
        const validation=inline?await call('validate_project'):await call('validate_geckolib_file',{geo_path:geo,animation_path:animation});
        report.push({id:r.id,validation});
        const review={...r.clips[0],name:r.clips[0].name+'.review',bones:{...r.clips[0].bones,
            root:{scale:[{time:0,value:[.4,.4,.4]}]}}};
        await call('upsert_geckolib_animation',review);
        const frame=await client.callTool({name:'capture_geckolib_animation_frame',arguments:{animation:review.name,time:r.id==='arcing_surge'?.5:.55,
            width:512,height:512,angle_preset:'isometric_right',
            ...(!inline?{output_path:join(art,r.id+'.png'),overwrite:true}:{})}});
        if (inline) {
            const img=frame.content.find(c=>c.type==='image');
            if (!img) throw new Error(JSON.stringify(frame));
            writeFileSync(join(art,r.id+'.png'),Buffer.from(img.data,'base64'));
        }
        await call('delete_geckolib_animation',{name:review.name});
        console.log(r.id+' validated and captured');
        if (r!==rigs.at(-1)) await call('close_project');
    }
    writeFileSync(join(root,'tools/rituals/validation.json'),JSON.stringify(report,null,2)+'\n');
} finally { await client.close(); }
